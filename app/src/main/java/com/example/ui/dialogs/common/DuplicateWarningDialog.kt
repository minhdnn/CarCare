package com.example.ui.dialogs.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MaintenanceRecord
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.carCareColors

data class DuplicatePromptData(
    val existingRecord: MaintenanceRecord,
    val newRecord: MaintenanceRecord
)

@Composable
fun DuplicateWarningDialog(
    promptData: DuplicatePromptData,
    onDismiss: () -> Unit,
    onReplaceOld: (existingRecordId: Long, newRecord: MaintenanceRecord) -> Unit,
    onSaveAsNew: (newRecord: MaintenanceRecord) -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()

    val existing = promptData.existingRecord
    val newRec = promptData.newRecord
    val existingDateStr = FormatUtils.formatDate(existing.timestamp, datePattern, language)

    CarCareDialogFrame(
        title = if (isVi) "Trùng lặp trong ngày" else "Same-Day Duplicate",
        subtitle = if (isVi) {
            "Đã có '${existing.title}' ngày $existingDateStr"
        } else {
            "'${existing.title}' already logged on $existingDateStr"
        },
        headerIconKey = "alert",
        headerCustomIcon = LucideIcons.AlertTriangle,
        headerAccentColor = colors.amber,
        onDismiss = onDismiss,
        customFooter = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onReplaceOld(existing.id, newRec) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.amber,
                        contentColor = carCareButtonContentColor(colors.amber)
                    ),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_replace_old_record")
                ) {
                    Text(if (isVi) "Thay thế bản ghi cũ" else "Replace Existing Record", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = { onSaveAsNew(newRec) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceSecondary,
                        contentColor = colors.textPrimary
                    ),
                    border = BorderStroke(1.dp, colors.outline),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_keep_both_records")
                ) {
                    Text(
                        if (isVi) "Lưu thêm bản ghi mới (Giữ cả hai)" else "Save as New Record (Keep Both)",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        }
    ) {
        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            border = appCardBorder(colors.subtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (isVi) "Bản ghi cũ đã lưu trước đó" else "Existing Saved Record",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                val costPrefix = if (isVi) "Chi phí" else "Cost"
                val itemsPrefix = if (isVi) "Hạng mục" else "Items"
                Text(
                    text = "$costPrefix: ${FormatUtils.formatMoney(existing.cost, unitConfig, language)}" +
                        (if (existing.odometer > 0) " • ODO: ${FormatUtils.formatKm(existing.odometer, unitConfig, language)}" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary
                )
                if (existing.itemsDone.isNotBlank()) {
                    Text(
                        text = "$itemsPrefix: ${existing.itemsDone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.subtleDivider)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isVi) "Bản ghi mới bạn vừa nhập" else "New Record Just Entered",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentBlue,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$costPrefix: ${FormatUtils.formatMoney(newRec.cost, unitConfig, language)}" +
                        (if (newRec.odometer > 0) " • ODO: ${FormatUtils.formatKm(newRec.odometer, unitConfig, language)}" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary
                )
                if (newRec.itemsDone.isNotBlank()) {
                    Text(
                        text = "$itemsPrefix: ${newRec.itemsDone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}
