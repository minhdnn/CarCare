package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Vehicle
import com.example.domain.LatestOdoCheckIn
import com.example.domain.model.FuelAnalytics
import com.example.domain.model.MonthlyExpenseSummary
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.carCareColors

@Composable
internal fun HeroTelemetryCard(
    vehicle: Vehicle?,
    carColor: Color,
    monthlySummary: MonthlyExpenseSummary,
    latestOdoCheckIn: LatestOdoCheckIn? = null,
    fuelAnalytics: FuelAnalytics = FuelAnalytics(),
    onUpdateOdoClick: () -> Unit,
    onManageCheckpointsClick: () -> Unit,
    onCostTileClick: () -> Unit,
    onFuelTileClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = vehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val isDark = colors.isDark
    val effectiveOdo = maxOf(vehicle?.currentOdo ?: 0, latestOdoCheckIn?.odometer ?: 0)
    val heroShape = RoundedCornerShape(22.dp)
    val heroAccent = if (isDark) {
        lerp(carColor, colors.accentBlue, 0.35f)
    } else {
        lerp(carColor, colors.accentBlueStrong, 0.25f)
    }
    val mintColor = colors.mint
    val amberColor = colors.amber
    val energyAccent = if (unitCfg.isElectric) colors.accentBlue else amberColor

    val tileBg = if (isDark) Color(0xFF1A253D) else Color(0xFFF3F6FB)
    val tileBorderColor = if (isDark) Color.White.copy(alpha = 0.11f) else colors.outline
    val checkInBg = if (isDark) Color(0xFF1B2742) else Color(0xFFF3F6FB)
    val checkInBorder = if (isDark) Color.White.copy(alpha = 0.15f) else colors.outline
    val heroMutedText = if (isDark) Color(0xFF93A3C2) else Color(0xFF4B5B73)

    val odoNumberText = FormatUtils.formatPlainInteger(effectiveOdo, unitCfg, language)
    val odoUnitLabel = unitCfg.distance.shortSymbol
    val unitFontFamily = MaterialTheme.typography.labelLarge.fontFamily

    val odoAnnotated = remember(odoNumberText, odoUnitLabel, unitFontFamily, colors.textPrimary, colors.textSecondary) {
        buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 29.sp,
                    letterSpacing = (-0.8).sp,
                    color = colors.textPrimary
                )
            ) {
                append(odoNumberText)
            }
            append(" ")
            withStyle(
                SpanStyle(
                    fontFamily = unitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = colors.textSecondary
                )
            ) {
                append(odoUnitLabel)
            }
        }
    }

    val totalMonthly = monthlySummary.totalCost.coerceAtLeast(0.0)
    val fuelMonthly = monthlySummary.fuelCost.coerceAtLeast(0.0)
    val fuelShareRatio = if (totalMonthly > 0.0) (fuelMonthly / totalMonthly).toFloat().coerceIn(0f, 1f) else 0f
    val fuelSharePercent = (fuelShareRatio * 100f).toInt()

    Surface(
        shape = heroShape,
        color = colors.surfacePrimary,
        border = null,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .drawBehind {
                    // Calm satin architectural surface
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF151F35), Color(0xFF10182A))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xFFF6F8FC))
                            },
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    // Subtle single-accent corner touch from active vehicle color
                    val arcCenter = Offset(size.width * 0.94f, size.height * 0.06f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heroAccent.copy(alpha = if (isDark) 0.12f else 0.065f),
                                Color.Transparent
                            ),
                            center = arcCenter,
                            radius = size.width * 0.50f
                        ),
                        center = arcCenter,
                        radius = size.width * 0.50f
                    )
                    // Whisper-quiet precision gauge hairline arcs
                    drawCircle(
                        color = heroAccent.copy(alpha = if (isDark) 0.14f else 0.10f),
                        center = arcCenter,
                        radius = 44.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = (if (isDark) Color.White else colors.outline).copy(alpha = if (isDark) 0.06f else 0.28f),
                        center = arcCenter,
                        radius = 70.dp.toPx(),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    // Whisper-thin top highlight hairline
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                if (isDark) Color.White.copy(alpha = 0.10f) else Color.White,
                                heroAccent.copy(alpha = if (isDark) 0.22f else 0.18f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.12f, 1.8.dp.toPx()),
                        end = Offset(size.width * 0.92f, 1.8.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx()
                    )
                    // Outer architectural border drawn last so fill never covers it
                    val borderStroke = 1.dp.toPx()
                    val half = borderStroke * 0.5f
                    val corner = 22.dp.toPx() - half
                    drawRoundRect(
                        brush = if (isDark) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    heroAccent.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.06f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(colors.outline, colors.outline),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        },
                        topLeft = Offset(half, half),
                        size = Size((size.width - borderStroke).coerceAtLeast(0f), (size.height - borderStroke).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = borderStroke)
                    )
                }
        ) {
            // Foreground 2-tier minimalist Hero content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tier 1: Compact Odometer Anchor + Check-in Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onUpdateOdoClick)
                            .padding(end = 8.dp, top = 1.dp, bottom = 1.dp)
                            .testTag("btn_quick_update_odo"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(heroAccent)
                            )
                            Text(
                                text = "ODOMETER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = 1.1.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = heroMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = LucideIcons.Pencil,
                                contentDescription = if (isVi) "Cập nhật ODO" else "Update ODO",
                                tint = heroMutedText,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = odoAnnotated,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Clock,
                                contentDescription = null,
                                tint = heroMutedText,
                                modifier = Modifier.size(10.5.dp)
                            )
                            val updatedCaption = if (latestOdoCheckIn != null && latestOdoCheckIn.timestamp > 0L) {
                                val shortDate = FormatUtils.formatDateShort(latestOdoCheckIn.timestamp, datePattern, language)
                                if (isVi) "Cập nhật $shortDate" else "Updated $shortDate"
                            } else {
                                if (isVi) "Chạm để cập nhật số km" else "Tap to update reading"
                            }
                            Text(
                                text = updatedCaption,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = heroMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.TopEnd,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onManageCheckpointsClick)
                            .testTag("btn_hero_checkpoint")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = checkInBg,
                            border = BorderStroke(1.dp, checkInBorder),
                            shadowElevation = 0.dp,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.MapPin,
                                    contentDescription = if (isVi) "Quản lý mốc ODO" else "Manage ODO check-ins",
                                    tint = if (isDark) colors.accentBlue else colors.accentBlueStrong,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Check-in",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) colors.accentBlue else colors.accentBlueStrong,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Tier 2: Minimalist Twin Row — Monthly Total Spend & Monthly Fuel/EV Spend
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val monthShortNumber = remember(monthlySummary.monthName) {
                        Regex("""(\d{1,2})\s*/""").find(monthlySummary.monthName)?.groupValues?.getOrNull(1)
                    }
                    val spendTitle = if (isVi) {
                        if (monthShortNumber != null) "Chi tháng $monthShortNumber" else "Chi tháng này"
                    } else {
                        "Monthly Spend"
                    }

                    Surface(
                        onClick = onCostTileClick,
                        shape = RoundedCornerShape(14.dp),
                        color = tileBg,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, tileBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("monthly_cost_tile")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(colors.accentBlue.copy(alpha = if (isDark) 0.18f else 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.TrendingUp,
                                                contentDescription = null,
                                                tint = colors.accentBlue,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                        Text(
                                            text = spendTitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 13.sp,
                                                letterSpacing = (-0.1).sp
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = LucideIcons.ChevronRight,
                                        contentDescription = if (isVi) "Xem chi phí" else "View expenses",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatMoney(monthlySummary.totalCost, unitCfg, language),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 16.sp,
                                        letterSpacing = (-0.3).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            if (totalMonthly > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDark) Color.White.copy(alpha = 0.09f) else colors.outline.copy(alpha = 0.48f)
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                                        ) {
                                            if (fuelShareRatio > 0.005f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(fuelShareRatio)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(energyAccent)
                                                )
                                            }
                                            val otherRatio = (1f - fuelShareRatio).coerceAtLeast(0f)
                                            if (otherRatio > 0.005f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(otherRatio)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(mintColor)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "$fuelSharePercent%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = energyAccent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isVi) "Chưa có chi phí" else "No spend yet",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val energySpendTitle = when {
                        unitCfg.isElectric && isVi -> "Sạc tháng này"
                        unitCfg.isElectric -> "EV Charging"
                        isVi -> "Xăng tháng này"
                        else -> "Monthly Fuel"
                    }
                    val energySubtitle = when {
                        monthlySummary.fuelLiters > 0.0 -> FormatUtils.formatLiters(monthlySummary.fuelLiters, unitCfg, language)
                        unitCfg.isElectric -> if (isVi) "Chưa sạc tháng này" else "No charges yet"
                        else -> if (isVi) "Chưa đổ tháng này" else "No fill-ups yet"
                    }

                    Surface(
                        onClick = onFuelTileClick,
                        shape = RoundedCornerShape(14.dp),
                        color = tileBg,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, tileBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("hero_monthly_fuel_tile")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(energyAccent.copy(alpha = if (isDark) 0.18f else 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (unitCfg.isElectric) LucideIcons.Zap else LucideIcons.Fuel,
                                                contentDescription = null,
                                                tint = energyAccent,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                        Text(
                                            text = energySpendTitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 13.sp,
                                                letterSpacing = (-0.1).sp
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = LucideIcons.ChevronRight,
                                        contentDescription = if (isVi) "Xem nhiên liệu" else "View fuel",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatMoney(monthlySummary.fuelCost, unitCfg, language),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 16.sp,
                                        letterSpacing = (-0.3).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = energySubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
