package com.example.ui.dialogs.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MaintenanceRecord
import com.example.domain.CarCareCleanupPolicy
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.EmptyStateCard
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.SegmentedTabBar
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors

@Composable
fun CarCareCleanupDialog(
    candidateRecords: List<MaintenanceRecord>,
    trashedRecords: List<MaintenanceRecord>,
    onMoveToTrash: (List<Long>) -> Unit,
    onRestoreRecords: (List<Long>) -> Unit,
    onDeleteForever: (List<Long>) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit,
    initialTab: Int = 0
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedCandidateIds by remember {
        mutableStateOf(candidateRecords.map { it.id }.toSet())
    }
    var hasSeededInitialCandidates by remember { mutableStateOf(candidateRecords.isNotEmpty()) }
    var pendingDeleteForeverRecord by remember { mutableStateOf<MaintenanceRecord?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }

    LaunchedEffect(candidateRecords) {
        val validIds = candidateRecords.map { it.id }.toSet()
        selectedCandidateIds = if (!hasSeededInitialCandidates && validIds.isNotEmpty()) {
            hasSeededInitialCandidates = true
            validIds
        } else {
            selectedCandidateIds.intersect(validIds)
        }
    }

    val cutoffMs = remember { CarCareCleanupPolicy.oneMonthCutoffMs() }
    val cutoffDateLabel = remember(cutoffMs, datePattern, language) {
        FormatUtils.formatDate(cutoffMs, datePattern, language)
    }

    CarCareDialogFrame(
        title = strings.cleanupDialogTitle,
        subtitle = strings.cleanupDialogSubtitle,
        headerIconKey = "car_care",
        headerCustomIcon = LucideIcons.Trash2,
        headerAccentColor = colors.amber,
        closeTestTag = "close_cleanup_dialog",
        onDismiss = onDismiss,
        customFooter = {
            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSecondary,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(strings.close, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val ids = selectedCandidateIds.toList()
                            if (ids.isNotEmpty()) {
                                onMoveToTrash(ids)
                            }
                        },
                        enabled = selectedCandidateIds.isNotEmpty(),
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.amber,
                            contentColor = carCareButtonContentColor(colors.amber),
                            disabledContainerColor = colors.surfaceHighest,
                            disabledContentColor = colors.textTertiary
                        ),
                        modifier = Modifier
                            .weight(1.7f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_move_cleanup_to_trash")
                    ) {
                        Icon(LucideIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${strings.cleanupMoveToTrashBtn} (${selectedCandidateIds.size})",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (trashedRecords.isNotEmpty()) {
                                onRestoreRecords(trashedRecords.map { it.id })
                            }
                        },
                        enabled = trashedRecords.isNotEmpty(),
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.accentBlue.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                            contentColor = colors.accentBlue,
                            disabledContainerColor = colors.surfaceSecondary,
                            disabledContentColor = colors.textTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_restore_all_trash")
                    ) {
                        Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.cleanupRestoreAllBtn,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { confirmEmptyTrash = true },
                        enabled = trashedRecords.isNotEmpty(),
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.racingRed,
                            contentColor = carCareButtonContentColor(colors.racingRed),
                            disabledContainerColor = colors.surfaceHighest,
                            disabledContentColor = colors.textTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_empty_trash")
                    ) {
                        Icon(LucideIcons.Trash2, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.cleanupEmptyTrashBtn,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) {
        SegmentedTabBar(
            tabs = listOf(
                "${strings.cleanupTabZeroCost} (${candidateRecords.size})",
                "${strings.cleanupTabTrash} (${trashedRecords.size})"
            ),
            selectedIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(horizontal = 0.dp),
            testTagPrefix = "cleanup_tab"
        )

        if (selectedTab == 0) {
            // Banner explaining 1-month retention
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.45f else 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = LucideIcons.Info,
                        contentDescription = null,
                        tint = colors.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${strings.cleanupCutoffBannerPrefix} $cutoffDateLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.cleanupRecentKeptNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (candidateRecords.isEmpty()) {
                EmptyStateCard(
                    icon = LucideIcons.CheckCircle2,
                    title = strings.cleanupEmptyTitle,
                    subtitle = strings.cleanupEmptySubtitle
                )
            } else {
                val allSelected = selectedCandidateIds.size == candidateRecords.size && candidateRecords.isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedCandidateIds.size}/${candidateRecords.size}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentBlue
                    )
                    TextButton(
                        onClick = {
                            selectedCandidateIds = if (allSelected) {
                                emptySet()
                            } else {
                                candidateRecords.map { it.id }.toSet()
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cleanup_select_all_toggle")
                    ) {
                        Text(
                            text = if (allSelected) strings.cleanupDeselectAll else strings.cleanupSelectAll,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentBlue
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidateRecords.forEach { rec ->
                        val isChecked = rec.id in selectedCandidateIds
                        val displayTitle = strings.carCareSubItemTitle(rec.title)
                        val dateStr = FormatUtils.formatDate(rec.timestamp, datePattern, language)
                        val odoStr = if (rec.odometer > 0) " • ${FormatUtils.formatKm(rec.odometer, unitConfig, language)}" else ""
                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = if (isChecked) {
                                colors.amber.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                            } else {
                                colors.surfaceSecondary
                            },
                            border = if (isChecked) {
                                BorderStroke(1.dp, colors.amber.copy(alpha = 0.55f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppUiTokens.InnerCardShape)
                                .clickable {
                                    selectedCandidateIds = if (isChecked) {
                                        selectedCandidateIds - rec.id
                                    } else {
                                        selectedCandidateIds + rec.id
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedCandidateIds = if (checked) {
                                            selectedCandidateIds + rec.id
                                        } else {
                                            selectedCandidateIds - rec.id
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.amber,
                                        checkmarkColor = carCareButtonContentColor(colors.amber),
                                        uncheckedColor = colors.textTertiary
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("cleanup_item_checkbox_${rec.id}")
                                )
                                CategoryIconBadge(
                                    iconKey = rec.iconKey.ifBlank { "car_care" },
                                    size = 34.dp,
                                    iconSize = 17.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$dateStr$odoStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfacePrimary
                                ) {
                                    Text(
                                        text = FormatUtils.formatMoney(0.0, unitConfig, language),
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Tab 2: 30-day Trash ("Mục đã xóa")
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = LucideIcons.Clock,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.cleanupTrashBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (trashedRecords.isEmpty()) {
                EmptyStateCard(
                    icon = LucideIcons.Trash2,
                    title = strings.cleanupTrashEmptyTitle,
                    subtitle = strings.cleanupTrashEmptySubtitle
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    trashedRecords.forEach { rec ->
                        val displayTitle = strings.carCareSubItemTitle(rec.title)
                        val recordDateStr = FormatUtils.formatDate(rec.timestamp, datePattern, language)
                        val deletedDateStr = FormatUtils.formatDate(rec.deletedAt ?: rec.timestamp, datePattern, language)
                        val daysLeft = CarCareCleanupPolicy.remainingTrashDays(rec)
                        val daysLeftLabel = strings.formatDeletedDaysRemaining(daysLeft)
                        val isExpiringSoon = daysLeft <= 5

                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = colors.surfaceSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trashed_record_card_${rec.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CategoryIconBadge(
                                        iconKey = rec.iconKey.ifBlank { "car_care" },
                                        size = 36.dp,
                                        iconSize = 18.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (strings.isVietnamese()) {
                                                "Ghi ngày $recordDateStr • Đã xóa $deletedDateStr"
                                            } else {
                                                "Logged $recordDateStr • Deleted $deletedDateStr"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = (if (isExpiringSoon) colors.racingRed else colors.amber)
                                            .copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                                    ) {
                                        Text(
                                            text = daysLeftLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isExpiringSoon) colors.racingRed else colors.amber,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalButton(
                                        onClick = { onRestoreRecords(listOf(rec.id)) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colors.primaryContainer,
                                            contentColor = colors.accentBlue
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_restore_trashed_${rec.id}")
                                    ) {
                                        Icon(LucideIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(strings.cleanupRestoreBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { pendingDeleteForeverRecord = rec },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("btn_delete_forever_trashed_${rec.id}")
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Trash2,
                                            contentDescription = strings.cleanupDeleteForeverBtn,
                                            tint = colors.racingRed,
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
    }

    if (pendingDeleteForeverRecord != null) {
        val rec = pendingDeleteForeverRecord!!
        DeleteConfirmDialog(
            title = strings.cleanupConfirmDeleteSingleTitle,
            message = "${strings.carCareSubItemTitle(rec.title)} — ${strings.cleanupConfirmDeleteSingleMessage}",
            onConfirm = { onDeleteForever(listOf(rec.id)) },
            onDismiss = { pendingDeleteForeverRecord = null }
        )
    }

    if (confirmEmptyTrash) {
        DeleteConfirmDialog(
            title = strings.cleanupConfirmEmptyTitle,
            message = strings.cleanupConfirmEmptyMessage,
            onConfirm = onEmptyTrash,
            onDismiss = { confirmEmptyTrash = false }
        )
    }
}
