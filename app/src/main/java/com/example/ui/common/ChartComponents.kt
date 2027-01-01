package com.example.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.VehicleUnitConfig
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors

internal fun shouldShowAnnualBarLabels(barCount: Int): Boolean = barCount in 1..6

internal fun formatAnnualBarTotalLabel(
    amount: Double,
    unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig,
    language: AppLanguage = FormatUtils.currentLanguage
): String = FormatUtils.formatMoneyCompact(amount, unitConfig, language)

@Composable
internal fun ChartSelectedBanner(
    title: String,
    valueText: String,
    accent: Color,
    subtitle: String? = null,
    secondaryValueText: String? = null,
    secondaryAccent: Color = accent,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.ChipShape,
        color = accent.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
        border = appCardBorder(accent.copy(alpha = 0.38f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = valueText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (!secondaryValueText.isNullOrBlank()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Text(
                            text = secondaryValueText,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = secondaryAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 13.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
internal fun ChartBarTopLabelsRow(
    values: List<Double>,
    selectedIndex: Int?,
    accent: Color,
    includeZeroLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val unitConfig = LocalVehicleUnitConfig.current
    val language = LocalAppLanguage.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        values.forEachIndexed { idx, valAmt ->
            val isSel = selectedIndex == idx
            val labelText = when {
                valAmt > 0.0 -> formatAnnualBarTotalLabel(valAmt, unitConfig, language)
                includeZeroLabel -> formatAnnualBarTotalLabel(0.0, unitConfig, language)
                else -> ""
            }
            Text(
                text = labelText,
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSel -> accent
                    includeZeroLabel -> colors.textPrimary
                    else -> colors.textSecondary
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
internal fun ChartAxisLabelsRow(
    labels: List<String>,
    selectedIndex: Int?,
    accent: Color,
    isDense: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        labels.forEachIndexed { idx, label ->
            val isSel = selectedIndex == idx
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                fontSize = if (isDense) 9.5.sp else 11.sp,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                color = if (isSel) accent else colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
