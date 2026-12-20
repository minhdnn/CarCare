package com.example.ui.dialogs.vehicle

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Vehicle
import com.example.ui.common.AppUiTokens
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.VehiclePlateBadge
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleSwitcherSheet(
    vehicles: List<Vehicle>,
    activeVehicleId: Long?,
    onSelectVehicle: (Long) -> Unit,
    onAddNewVehicle: () -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onRequestDeleteVehicle: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = AppUiTokens.SheetShape,
        containerColor = if (colors.isDark) colors.surfacePrimary else colors.background,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.34f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Refined Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentBlue.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Car,
                            contentDescription = null,
                            tint = colors.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = if (isVi) "Xe của tôi" else "My Vehicles",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
                            border = BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline)
                        ) {
                            Text(
                                text = "${vehicles.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onAddNewVehicle,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.accentBlue.copy(alpha = if (colors.isDark) 0.20f else 0.12f),
                        contentColor = colors.accentBlue
                    ),
                    border = BorderStroke(1.dp, colors.accentBlue.copy(alpha = if (colors.isDark) 0.40f else 0.46f)),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_add_vehicle")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.add,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                items(vehicles, key = { it.id }) { car ->
                    val isSelected = car.id == activeVehicleId
                    VehicleCompactCard(
                        vehicle = car,
                        isSelected = isSelected,
                        onSelect = {
                            if (!isSelected) {
                                onSelectVehicle(car.id)
                            }
                            onDismiss()
                        },
                        onEdit = { onEditVehicle(car) },
                        onDelete = { onRequestDeleteVehicle(car) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleCompactCard(
    vehicle: Vehicle,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isDark = colors.isDark
    val accent = Color(vehicle.colorHex).adaptiveAccent(isDark)
    val unitCfg = vehicle.unitConfig()
    val cardShape = RoundedCornerShape(18.dp)

    val baseBg = if (isDark) colors.surfaceSecondary else colors.surfacePrimary
    val cardGradient = Brush.horizontalGradient(
        colors = if (isDark) {
            if (isSelected) {
                listOf(lerp(baseBg, accent, 0.18f), lerp(baseBg, accent, 0.06f), baseBg)
            } else {
                listOf(lerp(baseBg, accent, 0.09f), lerp(baseBg, accent, 0.02f), baseBg)
            }
        } else {
            if (isSelected) {
                listOf(lerp(baseBg, accent, 0.11f), lerp(baseBg, accent, 0.03f), baseBg)
            } else {
                listOf(lerp(baseBg, accent, 0.06f), lerp(baseBg, accent, 0.01f), baseBg)
            }
        }
    )

    val borderStroke = if (isSelected) {
        BorderStroke(
            width = if (isDark) 1.4.dp else 1.5.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accent.copy(alpha = if (isDark) 0.90f else 0.92f),
                    accent.copy(alpha = if (isDark) 0.38f else 0.50f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accent.copy(alpha = if (isDark) 0.50f else 0.58f),
                    if (isDark) colors.subtleDivider else colors.outline
                )
            )
        )
    }

    Surface(
        shape = cardShape,
        color = baseBg,
        shadowElevation = if (isDark) 0.dp else if (isSelected) 3.dp else 1.dp,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onSelect)
            .testTag("vehicle_card_${vehicle.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .drawBehind {
                    // Clear color identity stripe on every vehicle card
                    drawRect(
                        color = accent.copy(
                            alpha = if (isSelected) 0.95f else if (isDark) 0.72f else 0.80f
                        ),
                        topLeft = Offset.Zero,
                        size = Size((if (isSelected) 4.dp else 3.5.dp).toPx(), size.height)
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 14.dp,
                        end = 4.dp,
                        top = 12.dp,
                        bottom = 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vehicle icon emblem tinted with the car's chosen color
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            accent.copy(
                                alpha = if (isSelected) {
                                    if (isDark) 0.28f else 0.19f
                                } else {
                                    if (isDark) 0.17f else 0.12f
                                }
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            accent.copy(
                                alpha = if (isSelected) {
                                    if (isDark) 0.50f else 0.44f
                                } else {
                                    if (isDark) 0.30f else 0.28f
                                }
                            )
                        ),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = LucideIcons.Car,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Vehicle info column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(vehicle.colorHex))
                        )
                        Text(
                            text = vehicle.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = LucideIcons.CheckCircle2,
                                contentDescription = strings.activeVehicleBadge,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (vehicle.isElectric()) {
                            CompactTagPill(
                                text = "EV",
                                color = colors.accentBlue
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehiclePlateBadge(plateNumber = vehicle.plateNumber, accentColor = accent)
                        Text(
                            text = FormatUtils.formatKm(vehicle.currentOdo, unitCfg, language),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) accent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Edit icon ONLY on selected vehicle; Delete icon always available on every vehicle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    if (isSelected) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_edit_active_vehicle")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.40f else 0.36f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = LucideIcons.Pencil,
                                        contentDescription = strings.editVehicleDesc,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_delete_vehicle_${vehicle.id}")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Trash2,
                            contentDescription = strings.deleteVehicleDesc,
                            tint = colors.racingRed.copy(alpha = if (isSelected) 0.90f else 0.72f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTagPill(
    text: String,
    color: Color
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = color.copy(alpha = if (colors.isDark) 0.20f else 0.13f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}
