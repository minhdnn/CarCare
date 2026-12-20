package com.example.ui.dialogs.entry

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionShortcut
import com.example.domain.CarCareOrderHelper
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.LucideIcons
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

@Composable
fun UniversalExpensePickerDialog(
    quickActions: List<QuickActionShortcut>,
    allCareTasks: List<MaintenanceTaskTemplate>,
    onSelectPrimaryCategory: (PrimaryExpenseCategory) -> Unit,
    onSelectCareTask: (MaintenanceTaskTemplate) -> Unit,
    onBatchCareClick: () -> Unit,
    onSelectCustomShortcut: (QuickActionShortcut) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isElectric = unitCfg.isElectric
    val isVi = strings.isVietnamese()
    val hiddenDesc = if (isVi) "Đang ẩn ở màn chính" else "Hidden on Overview"
    val activeCareTasks = remember(allCareTasks) {
        val sorted = CarCareOrderHelper.sortedForDisplay(
            allCareTasks.filter {
                !it.isArchived && (ExpenseCategories.isCarCareType(it.category) || it.isPinnedToQuickActions)
            }
        )
        sorted.filter { it.isPinnedToQuickActions } + sorted.filter { !it.isPinnedToQuickActions }
    }
    val customShortcuts = remember(quickActions) {
        quickActions.filter { !it.isBuiltIn }.sortedBy { it.sortOrder }
    }

    CarCareDialogFrame(
        title = if (isVi) "Chọn mục ghi nhận chi phí" else "Choose Expense Item",
        subtitle = null,
        headerIconKey = "car_care",
        headerCustomIcon = LucideIcons.Plus,
        headerAccentColor = colors.accentBlue,
        closeTestTag = "btn_close_universal_expense_picker",
        onDismiss = onDismiss,
        customFooter = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceSecondary,
                    contentColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(strings.close, fontWeight = FontWeight.SemiBold)
            }
        }
    ) {
        // Section 1: All Primary Expense Categories (uniform 3-column grid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogSectionLabel(
                title = if (isVi) {
                    "Chỉ tiêu chi phí chính (${ExpenseCategories.allPrimary.size})"
                } else {
                    "Main Categories (${ExpenseCategories.allPrimary.size})"
                }
            )
            val primaryRows = remember { ExpenseCategories.allPrimary.chunked(3) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                primaryRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { category ->
                            val color = if (isElectric && category == PrimaryExpenseCategory.FUEL) {
                                colors.accentBlue
                            } else {
                                CarCareIcons.getColor(category.iconKey).adaptiveAccent(colors.isDark)
                            }
                            ExpensePickerGridTile(
                                title = if (isElectric && category == PrimaryExpenseCategory.FUEL) {
                                    strings.evCostTabFuel
                                } else {
                                    strings.categoryShortLabel(category)
                                },
                                iconKey = category.iconKey,
                                containerColor = if (colors.isDark) {
                                    lerp(colors.surfaceSecondary, color, 0.14f)
                                } else {
                                    lerp(colors.surfacePrimary, color, 0.055f)
                                },
                                borderColor = if (colors.isDark) {
                                    color.copy(alpha = 0.30f)
                                } else {
                                    lerp(colors.outline, color, 0.32f).copy(alpha = 0.78f)
                                },
                                titleFontWeight = FontWeight.SemiBold,
                                isHidden = false,
                                hiddenDescription = hiddenDesc,
                                onClick = {
                                    onDismiss()
                                    onSelectPrimaryCategory(category)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("universal_pick_cat_${category.code.lowercase()}")
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Section 2: Custom Shortcuts (uniform 2-column grid)
        if (customShortcuts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogSectionLabel(
                    title = if (isVi) {
                        "Lối tắt tùy chỉnh (${customShortcuts.size})"
                    } else {
                        "Custom Shortcuts (${customShortcuts.size})"
                    }
                )
                val customRows = remember(customShortcuts) { customShortcuts.chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { shortcut ->
                                val color = CarCareIcons.getColor(shortcut.iconKey).adaptiveAccent(colors.isDark)
                                Surface(
                                    shape = AppUiTokens.InnerCardShape,
                                    color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
                                    shadowElevation = 0.dp,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (colors.isDark) {
                                            colors.outline.copy(alpha = 0.72f)
                                        } else {
                                            lerp(colors.outline, color, 0.26f).copy(alpha = 0.78f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(AppUiTokens.InnerCardShape)
                                        .clickable {
                                            onDismiss()
                                            onSelectCustomShortcut(shortcut)
                                        }
                                        .testTag("universal_pick_shortcut_${shortcut.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .heightIn(min = 54.dp)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryIconBadge(
                                            iconKey = shortcut.iconKey,
                                            size = 30.dp,
                                            iconSize = 15.dp
                                        )
                                        Text(
                                            text = strings.dynamicQuickActionTitle(shortcut, isElectric),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!shortcut.isEnabled) {
                                            Icon(
                                                imageVector = LucideIcons.EyeOff,
                                                contentDescription = hiddenDesc,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Full Car Care Sub-Items List (uniform 3-column grid matching Section 1)
        if (activeCareTasks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogSectionLabel(
                    title = if (isVi) {
                        "Chăm sóc xe (${activeCareTasks.size})"
                    } else {
                        "Car Care (${activeCareTasks.size})"
                    },
                    trailing = {
                        Surface(
                            shape = AppUiTokens.ChipShape,
                            color = if (colors.isDark) colors.mint.copy(alpha = 0.16f) else lerp(colors.surfacePrimary, colors.mint, 0.10f),
                            border = BorderStroke(1.dp, colors.mint.copy(alpha = if (colors.isDark) 0.38f else 0.32f)),
                            modifier = Modifier
                                .clip(AppUiTokens.ChipShape)
                                .clickable {
                                    onDismiss()
                                    onBatchCareClick()
                                }
                                .testTag("universal_pick_batch_care")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.ClipboardCheck,
                                    contentDescription = null,
                                    tint = colors.mint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.multiItems,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.mint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                )

                val careRows = remember(activeCareTasks) { activeCareTasks.chunked(3) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    careRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { task ->
                                val color = CarCareIcons.getColor(task.iconKey).adaptiveAccent(colors.isDark)
                                ExpensePickerGridTile(
                                    title = strings.carCareSubItemTitle(task.title),
                                    iconKey = task.iconKey,
                                    containerColor = if (task.isPinnedToQuickActions) {
                                        if (colors.isDark) colors.surfaceElevated.copy(alpha = 0.52f) else colors.surfacePrimary
                                    } else {
                                        colors.surfaceSecondary
                                    },
                                    borderColor = when {
                                        task.isPinnedToQuickActions -> if (colors.isDark) {
                                            color.copy(alpha = 0.30f)
                                        } else {
                                            lerp(colors.outline, color, 0.30f).copy(alpha = 0.78f)
                                        }
                                        colors.isDark -> color.copy(alpha = 0.20f)
                                        else -> colors.outline.copy(alpha = 0.72f)
                                    },
                                    titleFontWeight = FontWeight.Medium,
                                    isHidden = !task.isPinnedToQuickActions,
                                    hiddenDescription = hiddenDesc,
                                    onClick = {
                                        onDismiss()
                                        onSelectCareTask(task)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("universal_pick_care_task_${task.id}")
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
    }
}

@Composable
private fun ExpensePickerGridTile(
    title: String,
    iconKey: String,
    containerColor: Color,
    borderColor: Color,
    titleFontWeight: FontWeight,
    isHidden: Boolean,
    hiddenDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = containerColor,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 90.dp)
        ) {
            if (isHidden) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfacePrimary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = LucideIcons.EyeOff,
                            contentDescription = hiddenDescription,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                CategoryIconBadge(
                    iconKey = iconKey,
                    size = 34.dp,
                    iconSize = 17.dp
                )
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.5.sp,
                    fontWeight = titleFontWeight,
                    color = colors.textPrimary,
                    minLines = 2,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
