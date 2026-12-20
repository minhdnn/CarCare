package com.example.ui.dialogs.task

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MaintenanceTaskTemplate
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.LucideIcons
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors

@Composable
fun ReorderCarCareTasksDialog(
    tasks: List<MaintenanceTaskTemplate>,
    onToggleTaskVisible: (MaintenanceTaskTemplate, Boolean) -> Unit,
    onMoveTask: (Long, Int) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    val visibleCount = tasks.count { it.isPinnedToQuickActions }

    CarCareDialogFrame(
        title = if (isVi) "Hiển thị & Sắp xếp" else "Visibility & Order",
        subtitle = if (isVi) {
            "Đang bật $visibleCount/${tasks.size} mục trên Tổng quan"
        } else {
            "$visibleCount/${tasks.size} items shown on Overview"
        },
        headerIconKey = "car_care",
        headerCustomIcon = LucideIcons.SlidersHorizontal,
        closeTestTag = "btn_close_reorder_care",
        scrollableBody = false,
        onDismiss = onDismiss,
        headerAction = {
            TextButton(
                onClick = onResetDefault,
                modifier = Modifier.testTag("btn_reset_care_order")
            ) {
                Text(
                    text = if (isVi) "Mặc định" else "Default",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentBlue
                )
            }
        },
        customFooter = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = carCareButtonContentColor(colors.accentBlue)
                ),
                shape = AppUiTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_done_reorder_care")
            ) {
                Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.done, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isVi) "Chưa có mục chăm sóc xe nào để sắp xếp." else "No car care items to reorder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                itemsIndexed(tasks, key = { _, item -> item.id }) { index, task ->
                    val isVisibleOnDashboard = task.isPinnedToQuickActions
                    val displayTitle = strings.carCareSubItemTitle(task.title)
                    Surface(
                        shape = AppUiTokens.InnerCardShape,
                        color = when {
                            isVisibleOnDashboard && !colors.isDark -> colors.surfacePrimary
                            isVisibleOnDashboard -> colors.surfaceSecondary
                            else -> colors.surfaceSecondary.copy(alpha = 0.6f)
                        },
                        border = appCardBorder(if (colors.isDark) colors.subtleDivider else colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reorder_care_row_${task.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isVisibleOnDashboard) {
                                            colors.accentBlue.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                                        } else {
                                            colors.surfaceElevated
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVisibleOnDashboard) {
                                        colors.accentBlue
                                    } else {
                                        colors.textSecondary
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.alpha(if (isVisibleOnDashboard) 1f else 0.5f)) {
                                CategoryIconBadge(
                                    iconKey = task.iconKey,
                                    size = 34.dp,
                                    iconSize = 16.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isVisibleOnDashboard) 1f else 0.72f)
                            ) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = when {
                                    !isVisibleOnDashboard -> if (isVi) "Đang ẩn (còn trong Nhiều mục)" else "Hidden (in Multi-select)"
                                    task.isReminderEnabled && task.intervalDays > 0 -> strings.everyDaysLabel(task.intervalDays)
                                    else -> if (isVi) "Ghi nhận theo nhu cầu" else "Log as needed"
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVisibleOnDashboard) {
                                        colors.textSecondary
                                    } else {
                                        colors.mint
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isVisibleOnDashboard,
                                onCheckedChange = { checked -> onToggleTaskVisible(task, checked) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = carCareButtonContentColor(colors.accentBlue),
                                    checkedTrackColor = colors.accentBlue,
                                    uncheckedThumbColor = colors.textSecondary,
                                    uncheckedTrackColor = colors.surfacePrimary,
                                    uncheckedBorderColor = colors.outline
                                ),
                                modifier = Modifier.testTag("switch_care_tile_visible_${task.id}")
                            )
                            IconButton(
                                onClick = { onMoveTask(task.id, -1) },
                                enabled = index > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_move_care_up_${task.id}")
                            ) {
                                Icon(
                                    imageVector = LucideIcons.ChevronUp,
                                    contentDescription = if (isVi) "Chuyển lên $displayTitle" else "Move up $displayTitle",
                                    tint = if (index > 0) colors.textPrimary else colors.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveTask(task.id, 1) },
                                enabled = index < tasks.lastIndex,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_move_care_down_${task.id}")
                            ) {
                                Icon(
                                    imageVector = LucideIcons.ChevronDown,
                                    contentDescription = if (isVi) "Chuyển xuống $displayTitle" else "Move down $displayTitle",
                                    tint = if (index < tasks.lastIndex) colors.textPrimary else colors.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
