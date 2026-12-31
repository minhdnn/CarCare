package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FuelAnchorIntervalSummary
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelAnchorPoint
import com.example.domain.FuelAnchorSource
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors
import kotlin.math.abs

@Composable
fun FuelMeasurementCard(
    anchorSummary: FuelAnchorIntervalSummary,
    onAnchorModeChange: (FuelAnchorMode) -> Unit = {},
    onSelectStartAnchor: (String) -> Unit = {},
    onSelectEndAnchor: (String) -> Unit = {},
    onSelectAnchorPair: (String?, String?) -> Unit = { start, end ->
        if (start != null) onSelectStartAnchor(start)
        if (end != null) onSelectEndAnchor(end)
    },
    onManageCheckpointsClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val summary = anchorSummary.baseSummary
    var showMeasurementPanel by remember { mutableStateOf(false) }
    var showAnchorPickerDialog by remember { mutableStateOf(false) }
    var showCutoffHelpDialog by remember { mutableStateOf(false) }

    val accent = colors.accentBlue
    val collapsedSubtitle = remember(summary, unitCfg, language, isVi) {
        val hasResult = summary.distanceKm > 0 && (summary.litersPer100Km != null || summary.costPer100Km != null)
        if (hasResult) {
            val parts = buildList {
                add(FormatUtils.formatKm(summary.distanceKm, unitCfg, language))
                summary.litersPer100Km?.let { add(FormatUtils.formatConsumption(it, unitCfg, language)) }
                    ?: summary.costPer100Km?.let {
                        add("${FormatUtils.formatMoneyCompact(it, unitCfg, language)}/${unitCfg.per100DistanceLabel()}")
                    }
            }
            parts.joinToString(" • ")
        } else {
            if (isVi) "Chưa đủ mốc ODO" else "Need 2+ ODO anchors"
        }
    }

    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_maint_interval_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = spring())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Minimalist header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(AppUiTokens.InnerCardShape)
                    .clickable { showMeasurementPanel = !showMeasurementPanel }
                    .testTag("btn_toggle_fuel_measurement"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Gauge,
                            contentDescription = if (isVi) "Đo tiêu hao ODO" else "ODO fuel economy",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isVi) "Tiêu hao ODO" else "ODO Economy",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!showMeasurementPanel) {
                            Text(
                                text = collapsedSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (showMeasurementPanel) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                    contentDescription = if (isVi) {
                        if (showMeasurementPanel) "Thu gọn tiêu hao ODO" else "Mở tiêu hao ODO"
                    } else {
                        if (showMeasurementPanel) "Collapse ODO economy" else "Expand ODO economy"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = showMeasurementPanel,
                enter = expandVertically(animationSpec = spring()) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring()) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    if (anchorSummary.eligibleAnchors.size < 2) {
                        Text(
                            text = if (isVi) "Cần ít nhất 2 mốc ODO để tính tiêu hao." else "At least 2 ODO anchors are needed to measure economy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        UnifiedAnchorPairCard(
                            startAnchor = anchorSummary.startAnchor,
                            endAnchor = anchorSummary.endAnchor,
                            accent = accent,
                            onClick = { showAnchorPickerDialog = true },
                            modifier = Modifier.testTag("btn_open_fuel_anchor_dialog")
                        )

                        // Clean minimalist metrics surface + tiny ? button for cutoff explanation
                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = accent.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fuel_maint_conclusion_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (summary.distanceKm > 0) {
                                            "${FormatUtils.formatKm(summary.distanceKm, unitCfg, language)} • ${strings.daysCountLabel(summary.durationDays)}"
                                        } else {
                                            if (isVi) "Chưa có số liệu" else "No data yet"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    IconButton(
                                        onClick = { showCutoffHelpDialog = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .testTag("btn_fuel_cutoff_help")
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.HelpCircle,
                                            contentDescription = if (isVi) "Giải thích số liệu cutoff" else "Explain cutoff calculation",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fuel_maint_cost_per_100km")
                                    ) {
                                        Text(
                                            text = if (isVi) "Chi phí / ${unitCfg.per100DistanceLabel()}" else "Cost / ${unitCfg.per100DistanceLabel()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = summary.costPer100Km?.let { FormatUtils.formatMoney(it, unitCfg, language) } ?: "--",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = accent
                                        )
                                        summary.costPerKm?.let {
                                            Text(
                                                text = "${FormatUtils.formatMoney(it, unitCfg, language)}/${unitCfg.distance.shortSymbol}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    VerticalDivider(
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp)
                                            .height(38.dp),
                                        thickness = 0.7.dp,
                                        color = accent.copy(alpha = 0.2f)
                                    )

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("txt_fuel_maint_liters_per_100km")
                                    ) {
                                        val isLow = summary.litersPer100Km != null &&
                                            unitCfg.isUnusuallyLowConsumption(summary.litersPer100Km)
                                        Text(
                                            text = if (unitCfg.isInverseEfficiency) {
                                                if (isVi) "Hiệu suất (${unitCfg.consumptionUnitLabel()})" else "Economy (${unitCfg.consumptionUnitLabel()})"
                                            } else {
                                                if (isVi) "Tiêu hao / ${unitCfg.per100DistanceLabel()}" else "Usage / ${unitCfg.per100DistanceLabel()}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = summary.litersPer100Km?.let { FormatUtils.formatConsumption(it, unitCfg, language) } ?: "--",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = if (isLow) colors.amber else colors.mint
                                        )
                                        if (summary.totalLiters > 0.0) {
                                            Text(
                                                text = FormatUtils.formatLiters(summary.totalLiters, unitCfg, language),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }

                                summary.avgPricePerLiter?.let { avgPrice ->
                                    HorizontalDivider(
                                        color = accent.copy(alpha = 0.16f),
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 6.dp)
                                            .testTag("txt_fuel_maint_avg_price_per_liter"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.fuelAvgPriceLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = FormatUtils.formatFuelPricePerUnit(avgPrice, unitCfg, language),
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        summary.warningMessage?.let { warning ->
                            Surface(
                                shape = AppUiTokens.InnerCardShape,
                                color = colors.warningContainer,
                                border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fuel_maint_interval_warning")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.AlertTriangle,
                                        contentDescription = null,
                                        tint = colors.amber,
                                        modifier = Modifier.padding(top = 1.dp).size(14.dp)
                                    )
                                    Text(
                                        text = warning,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCutoffHelpDialog) {
        FuelCutoffExplanationDialog(
            anchorSummary = anchorSummary,
            accent = accent,
            onDismiss = { showCutoffHelpDialog = false }
        )
    }

    if (showAnchorPickerDialog && anchorSummary.eligibleAnchors.size >= 2) {
        FuelAnchorPickerDialog(
            eligibleAnchors = anchorSummary.eligibleAnchors,
            currentStartKey = anchorSummary.startAnchor?.key,
            currentEndKey = anchorSummary.endAnchor?.key,
            accent = accent,
            onDismiss = { showAnchorPickerDialog = false },
            onResetAuto = {
                onSelectAnchorPair(null, null)
                showAnchorPickerDialog = false
            },
            onConfirmPair = { startKey, endKey ->
                onSelectAnchorPair(startKey, endKey)
                showAnchorPickerDialog = false
            }
        )
    }
}

@Composable
private fun FuelCutoffExplanationDialog(
    anchorSummary: FuelAnchorIntervalSummary,
    accent: Color,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val summary = anchorSummary.baseSummary
    CarCareDialogFrame(
        title = if (isVi) "Cách tính & Số liệu cutoff" else "Calculation & Cutoff Details",
        subtitle = if (summary.distanceKm > 0) {
            "${FormatUtils.formatKm(summary.distanceKm, unitCfg, language)} • ${strings.daysCountLabel(summary.durationDays)}"
        } else null,
        headerIconKey = if (unitCfg.isElectric) "spark_plug" else "fuel",
        headerCustomIcon = LucideIcons.HelpCircle,
        headerAccentColor = accent,
        onDismiss = onDismiss,
        dismissLabel = strings.close,
        confirmLabel = if (isVi) "Đã hiểu" else "Got it",
        confirmColor = accent,
        onConfirm = onDismiss,
        modifier = Modifier.testTag("fuel_cutoff_help_dialog")
    ) {
        Text(
            text = if (unitCfg.isElectric) {
                if (isVi) {
                    "Ứng dụng tính lượng điện năng (kWh) tiêu thụ thực tế giữa 2 mốc ODO bằng cách chia tỷ lệ theo ngày cho các lần sạc vắt ngang mốc đầu và mốc cuối (cutoff), tránh sai số do ngày sạc không trùng mốc ODO."
                } else {
                    "Energy consumption (kWh) between 2 ODO anchors is prorated by day for charging sessions spanning the start and end boundaries (cutoff), avoiding skew when charging dates differ from anchor dates."
                }
            } else {
                if (isVi) {
                    "Ứng dụng tính lượng nhiên liệu tiêu thụ thực tế giữa 2 mốc ODO bằng cách chia tỷ lệ theo ngày cho các lần đổ vắt ngang mốc đầu và mốc cuối (cutoff), tránh sai số do thời điểm đổ nhiên liệu không trùng ngày bảo dưỡng."
                } else {
                    "Fuel consumption between 2 ODO anchors is prorated by day for fills spanning the start and end boundaries (cutoff), avoiding skew when refueling dates differ from service dates."
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            lineHeight = 18.sp
        )

        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CutoffMetricLine(
                    label = if (unitCfg.isElectric) {
                        if (isVi) "Tổng đã sạc trong kỳ (${summary.grossFuelPaidCount} lần)" else "Gross charged in span (${summary.grossFuelPaidCount}x)"
                    } else {
                        if (isVi) "Tổng đã đổ trong kỳ (${summary.grossFuelPaidCount} lần)" else "Gross filled in span (${summary.grossFuelPaidCount}x)"
                    },
                    value = FormatUtils.formatMoney(summary.grossFuelPaid, unitCfg, language)
                )
                if (summary.hasBeforeCutoff) {
                    val litersNote = if (summary.beforeCutoffLitersIn > 0.0) {
                        " (${FormatUtils.formatLiters(summary.beforeCutoffLitersIn, unitCfg, language)})"
                    } else ""
                    CutoffMetricLine(
                        label = if (isVi) "Cutoff đầu kỳ (cộng vào)" else "Start cutoff (added)",
                        value = "+${FormatUtils.formatMoney(summary.beforeCutoffCostIn, unitCfg, language)}$litersNote"
                    )
                }
                if (summary.insideCost > 0.0) {
                    CutoffMetricLine(
                        label = if (unitCfg.isElectric) {
                            if (isVi) "Sạc trọn trong kỳ" else "Fully inside span"
                        } else {
                            if (isVi) "Đổ trọn trong kỳ" else "Fully inside span"
                        },
                        value = FormatUtils.formatMoney(summary.insideCost, unitCfg, language)
                    )
                }
                if (summary.hasAfterCutoff) {
                    CutoffMetricLine(
                        label = if (isVi) "Cutoff cuối kỳ (giữ lại)" else "End cutoff (kept)",
                        value = "+${FormatUtils.formatMoney(summary.afterCutoffCostKept, unitCfg, language)}"
                    )
                    if (summary.afterCutoffCostExcluded > 0.0) {
                        CutoffMetricLine(
                            label = if (isVi) "Chuyển sang kỳ sau" else "Carried to next span",
                            value = "-${FormatUtils.formatMoney(summary.afterCutoffCostExcluded, unitCfg, language)}"
                        )
                    }
                }
                HorizontalDivider(color = colors.subtleDivider)
                CutoffMetricLine(
                    label = if (isVi) "Tiêu thụ thực tế" else if (unitCfg.isElectric) "Net energy used" else "Net fuel consumed",
                    value = buildString {
                        append(FormatUtils.formatMoney(summary.totalFuelCost, unitCfg, language))
                        if (summary.totalLiters > 0.0) {
                            append(" • ${FormatUtils.formatLiters(summary.totalLiters, unitCfg, language)}")
                        }
                    },
                    highlight = true,
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun CutoffMetricLine(
    label: String,
    value: String,
    highlight: Boolean = false,
    accent: Color = MaterialTheme.carCareColors.accentBlue
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlight) accent else colors.textPrimary
        )
    }
}

@Composable
private fun UnifiedAnchorPairCard(
    startAnchor: FuelAnchorPoint?,
    endAnchor: FuelAnchorPoint?,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = MaterialTheme.carCareColors.surfaceSecondary,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnchorEndpointSummary(
                anchor = startAnchor,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = LucideIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            AnchorEndpointSummary(
                anchor = endAnchor,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            val strings = LocalAppStrings.current
            Icon(
                imageVector = LucideIcons.ChevronDown,
                contentDescription = if (strings.isVietnamese()) "Đổi chặng đo" else "Change measurement span",
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AnchorEndpointSummary(
    anchor: FuelAnchorPoint?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val colors = MaterialTheme.carCareColors
            if (anchor != null) {
                val (badgeLabel, badgeColor) = when (anchor.source) {
                    FuelAnchorSource.CHECKPOINT -> "CP" to colors.mint
                    FuelAnchorSource.FUEL -> (
                        if (unitCfg.isElectric) {
                            if (isVi) "Sạc" else "EV"
                        } else {
                            if (isVi) "Xăng" else "Fuel"
                        }
                    ) to colors.amber
                    FuelAnchorSource.MAINTENANCE -> (if (isVi) "BD" else "Svc") to accent
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = anchor?.title ?: if (isVi) "Chọn mốc" else "Select anchor",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (anchor != null) {
            Text(
                text = "${FormatUtils.formatKm(anchor.odometer, unitCfg, language)} • ${FormatUtils.formatDateShort(anchor.timestamp, datePattern, language)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FuelAnchorPickerDialog(
    eligibleAnchors: List<FuelAnchorPoint>,
    currentStartKey: String?,
    currentEndKey: String?,
    accent: Color,
    onDismiss: () -> Unit,
    onResetAuto: () -> Unit,
    onConfirmPair: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()

    var draftStartKey by remember(currentStartKey) { mutableStateOf(currentStartKey) }
    var draftEndKey by remember(currentEndKey) { mutableStateOf(currentEndKey) }
    var pendingFirstKey by remember { mutableStateOf<String?>(null) }
    var validationHint by remember { mutableStateOf<String?>(null) }

    val startPt = remember(eligibleAnchors, draftStartKey) {
        eligibleAnchors.firstOrNull { it.key == draftStartKey }
    }
    val endPt = remember(eligibleAnchors, draftEndKey) {
        eligibleAnchors.firstOrNull { it.key == draftEndKey }
    }
    val pendingPt = remember(eligibleAnchors, pendingFirstKey) {
        eligibleAnchors.firstOrNull { it.key == pendingFirstKey }
    }
    val sortedAnchors = remember(eligibleAnchors) {
        eligibleAnchors.sortedWith(compareByDescending<FuelAnchorPoint> { it.timestamp }.thenByDescending { it.odometer })
    }

    val isReadyToConfirm = pendingFirstKey == null &&
        startPt != null &&
        endPt != null &&
        startPt.key != endPt.key &&
        startPt.odometer != endPt.odometer &&
        OdoTimelineBoundsResolver.dayKey(startPt.timestamp) != OdoTimelineBoundsResolver.dayKey(endPt.timestamp)

    val colors = MaterialTheme.carCareColors
    CarCareDialogFrame(
        title = if (isVi) "Chọn chặng đo" else "Select Span",
        subtitle = if (isVi) "Chạm 2 mốc bất kỳ" else "Tap any 2 ODO anchors",
        headerIconKey = "fuel",
        headerCustomIcon = LucideIcons.Gauge,
        headerAccentColor = accent,
        onDismiss = onDismiss,
        dismissLabel = strings.close,
        confirmLabel = if (isVi) "Áp dụng" else "Apply",
        confirmEnabled = isReadyToConfirm,
        confirmColor = accent,
        confirmTestTag = "btn_confirm_fuel_anchor_pair",
        onConfirm = {
            val s = draftStartKey
            val e = draftEndKey
            if (s != null && e != null) {
                onConfirmPair(s, e)
            }
        },
        modifier = Modifier.testTag("fuel_anchor_picker_dialog")
    ) {
        // Selected range summary + Auto reset pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = if (pendingPt != null) colors.warningContainer else accent.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp,
                    if (pendingPt != null) colors.amber.copy(alpha = 0.35f) else accent.copy(alpha = 0.25f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (pendingPt != null) {
                        Text(
                            text = if (isVi) "Mốc 1: ${FormatUtils.formatKm(pendingPt.odometer, unitCfg, language)}"
                            else "Anchor 1: ${FormatUtils.formatKm(pendingPt.odometer, unitCfg, language)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.amber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isVi) "Chạm mốc thứ 2" else "Tap the 2nd anchor",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    } else if (startPt != null && endPt != null) {
                        val distKm = abs(endPt.odometer - startPt.odometer)
                        val days = (abs(endPt.timestamp - startPt.timestamp) / 86_400_000L).toInt()
                        Text(
                            text = "${FormatUtils.formatKm(startPt.odometer, unitCfg, language)} → ${FormatUtils.formatKm(endPt.odometer, unitCfg, language)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${FormatUtils.formatKm(distKm, unitCfg, language)} • ${strings.daysCountLabel(days)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1
                        )
                    }
                    validationHint?.let { hint ->
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.amber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onResetAuto,
                shape = AppUiTokens.ButtonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_auto_fuel_anchor")
            ) {
                Text(
                    text = if (isVi) "Tự động" else "Auto",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Unified compact list (Maintenance + ODO Check-in)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sortedAnchors.forEach { pt ->
                val isPendingFirst = pendingFirstKey == pt.key
                val isDraftStart = pendingFirstKey == null && draftStartKey == pt.key
                val isDraftEnd = pendingFirstKey == null && draftEndKey == pt.key
                val (sourceLabel, sourceColor) = when (pt.source) {
                    FuelAnchorSource.CHECKPOINT -> "Check-in" to colors.mint
                    FuelAnchorSource.FUEL -> (
                        if (unitCfg.isElectric) {
                            if (isVi) "Sạc EV" else "EV"
                        } else {
                            if (isVi) "Đổ xăng" else "Fuel"
                        }
                    ) to colors.amber
                    FuelAnchorSource.MAINTENANCE -> (if (isVi) "BD" else "Svc") to accent
                }

                val cardBorderColor = when {
                    isPendingFirst -> colors.amber
                    isDraftStart -> accent
                    isDraftEnd -> colors.mint
                    else -> colors.outline
                }
                val cardBg = when {
                    isPendingFirst -> colors.warningContainer.copy(alpha = 0.55f)
                    isDraftStart -> accent.copy(alpha = 0.08f)
                    isDraftEnd -> colors.mintContainer.copy(alpha = 0.45f)
                    else -> colors.surfaceSecondary.copy(alpha = 0.65f)
                }

                Surface(
                    shape = AppUiTokens.InnerCardShape,
                    color = cardBg,
                    border = BorderStroke(if (isPendingFirst || isDraftStart || isDraftEnd) 1.5.dp else 1.dp, cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(AppUiTokens.InnerCardShape)
                        .clickable {
                            validationHint = null
                            val firstKey = pendingFirstKey
                            if (firstKey == null) {
                                pendingFirstKey = pt.key
                            } else if (firstKey == pt.key) {
                                pendingFirstKey = null
                            } else {
                                val firstPt = eligibleAnchors.firstOrNull { it.key == firstKey }
                                if (firstPt != null) {
                                    if (firstPt.odometer == pt.odometer ||
                                        OdoTimelineBoundsResolver.dayKey(firstPt.timestamp) == OdoTimelineBoundsResolver.dayKey(pt.timestamp)
                                    ) {
                                        validationHint = if (isVi) {
                                            "Chọn 2 mốc khác ${unitCfg.distance.shortSymbol} và ngày"
                                        } else {
                                            "Pick 2 anchors with different ${unitCfg.distance.shortSymbol} & date"
                                        }
                                    } else {
                                        val ordered = listOf(firstPt, pt).sortedWith(
                                            compareBy<FuelAnchorPoint> { it.timestamp }.thenBy { it.odometer }
                                        )
                                        draftStartKey = ordered[0].key
                                        draftEndKey = ordered[1].key
                                        pendingFirstKey = null
                                    }
                                } else {
                                    pendingFirstKey = pt.key
                                }
                            }
                        }
                        .testTag("fuel_anchor_option_${pt.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = sourceColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = sourceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sourceColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = pt.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${FormatUtils.formatKm(pt.odometer, unitCfg, language)} • ${FormatUtils.formatDateShort(pt.timestamp, datePattern, language)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val pillText = when {
                            isPendingFirst -> if (isVi) "Mốc 1" else "1st"
                            isDraftStart -> if (isVi) "Đầu" else "Start"
                            isDraftEnd -> if (isVi) "Cuối" else "End"
                            else -> null
                        }
                        val pillColor = when {
                            isPendingFirst -> colors.amber
                            isDraftStart -> accent
                            isDraftEnd -> colors.mint
                            else -> colors.outline
                        }
                        if (pillText != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = pillColor
                            ) {
                                Text(
                                    text = pillText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = carCareButtonContentColor(pillColor),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

