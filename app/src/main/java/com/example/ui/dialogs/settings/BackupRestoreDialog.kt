package com.example.ui.dialogs.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.backup.BackupData
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors

@Composable
fun BackupRestoreDialog(
    vehicleCount: Int,
    taskCount: Int,
    recordCount: Int,
    previewData: BackupData? = null,
    onDismiss: () -> Unit,
    onExportFile: () -> Unit,
    onPickRestoreFile: () -> Unit,
    onInspectPastedJson: (String) -> Unit = {},
    onClearPreview: () -> Unit = {},
    onConfirmImport: (replaceExisting: Boolean, addMissingDefaults: Boolean) -> Unit = { _, _ -> }
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val isVi = strings.isVietnamese()

    var showPasteArea by remember { mutableStateOf(false) }
    var pastedJsonText by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(true) }
    var addMissingDefaults by remember { mutableStateOf(true) }

    CarCareDialogFrame(
        title = if (previewData == null) {
            if (isVi) "Sao lưu & Khôi phục" else "Backup & Restore"
        } else {
            if (isVi) "Xem trước dữ liệu nhập" else "Preview Backup Import"
        },
        subtitle = if (previewData == null) {
            if (isVi) "Hỗ trợ tệp sao lưu JSON v2 – v7" else "Supports JSON backups v2 – v7"
        } else {
            "CarCare Backup v${previewData.version} • ${FormatUtils.formatDate(previewData.exportedAt, datePattern, language)}"
        },
        headerIconKey = "backup",
        headerCustomIcon = LucideIcons.Database,
        headerAccentColor = colors.accentBlue,
        onDismiss = onDismiss,
        customFooter = {
            if (previewData == null) {
                FilledTonalButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceSecondary,
                        contentColor = colors.textPrimary
                    ),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(strings.close, fontWeight = FontWeight.Medium)
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = onClearPreview,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSecondary,
                            contentColor = colors.textPrimary
                        ),
                        shape = AppUiTokens.ButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(if (isVi) "Chọn lại" else "Re-select", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onConfirmImport(replaceExisting, addMissingDefaults) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBlue,
                            contentColor = carCareButtonContentColor(colors.accentBlue)
                        ),
                        shape = AppUiTokens.ButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_confirm_import_backup")
                    ) {
                        Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isVi) "Nhập ngay" else "Import Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        BackHandler(enabled = previewData != null) {
            onClearPreview()
        }
        if (previewData == null) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            LucideIcons.Database,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.accentBlue
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isVi) "Dữ liệu hiện có trên thiết bị" else "Current Device Data",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BackupStatColumn("$vehicleCount", if (isVi) "Xe" else "Vehicles", colors.accentBlue)
                        BackupStatColumn("$taskCount", if (isVi) "Mục nhanh" else "Care Items", colors.mint)
                        BackupStatColumn("$recordCount", if (isVi) "Lịch sử" else "History", colors.indigoAccent)
                    }
                }
            }

            Surface(
                shape = AppUiTokens.InputShape,
                color = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.38f else 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = LucideIcons.Info,
                        contentDescription = null,
                        tint = colors.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isVi) {
                            "Sao lưu đầy đủ xe, đơn vị tính, lịch sử (kể cả Mục đã xóa), nhắc nhở và cài đặt."
                        } else {
                            "Backs up vehicles, unit settings, history (including Trash), reminders, and app preferences."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }

            Button(
                onClick = onExportFile,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = carCareButtonContentColor(colors.accentBlue)
                ),
                shape = AppUiTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("export_backup_button")
            ) {
                Icon(LucideIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isVi) "Xuất tệp sao lưu (.json)" else "Export Backup (.json)", fontWeight = FontWeight.Bold)
            }

            FilledTonalButton(
                onClick = onPickRestoreFile,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceSecondary,
                    contentColor = colors.textPrimary
                ),
                shape = AppUiTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("restore_backup_button")
            ) {
                Icon(LucideIcons.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isVi) "Chọn tệp JSON để nhập" else "Choose JSON File to Import", fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = { showPasteArea = !showPasteArea },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_toggle_paste_json")
            ) {
                Icon(
                    imageVector = LucideIcons.FileText,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showPasteArea) {
                        if (isVi) "Ẩn ô dán văn bản JSON" else "Hide JSON text input"
                    } else {
                        if (isVi) "Hoặc dán nội dung JSON trực tiếp" else "Or paste raw JSON content"
                    },
                    color = colors.accentBlue
                )
            }

            AnimatedVisibility(visible = showPasteArea) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pastedJsonText,
                        onValueChange = { pastedJsonText = it },
                        label = { Text(if (isVi) "Dán nội dung tệp carcare_backup_*.json" else "Paste carcare_backup_*.json content") },
                        placeholder = { Text("{\n  \"app\": \"CarCare\",\n  \"version\": 7,\n  ...\n}") },
                        minLines = 4,
                        maxLines = 6,
                        shape = AppUiTokens.InputShape,
                        colors = carCareOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_backup_json_input")
                    )
                    Button(
                        onClick = { onInspectPastedJson(pastedJsonText) },
                        enabled = pastedJsonText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBlue,
                            contentColor = carCareButtonContentColor(colors.accentBlue),
                            disabledContainerColor = colors.surfaceHighest,
                            disabledContentColor = colors.textTertiary
                        ),
                        shape = AppUiTokens.ButtonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("inspect_pasted_json_btn")
                    ) {
                        Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isVi) "Kiểm tra & Xem trước JSON" else "Verify & Preview JSON", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val mainCar = previewData.vehicles.find { it.isDefault } ?: previewData.vehicles.firstOrNull()
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.42f else 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (mainCar != null) {
                        val noPlate = if (isVi) "Chưa có biển số" else "No plate"
                        Text(
                            text = "${mainCar.name} (${mainCar.plateNumber.ifBlank { noPlate }})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val odoStr = FormatUtils.formatKm(mainCar.currentOdo, mainCar.unitConfig(), language)
                        val yearSuffix = if (mainCar.year > 0) {
                            if (isVi) " • Đời ${mainCar.year}" else " • Year ${mainCar.year}"
                        } else ""
                        Text(
                            text = "ODO $odoStr$yearSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BackupStatColumn("${previewData.vehicles.size}", if (isVi) "Xe" else "Vehicles", colors.accentBlue)
                        BackupStatColumn("${previewData.tasks.size}", if (isVi) "Mục nhanh" else "Care Items", colors.mint)
                        BackupStatColumn("${previewData.records.size}", if (isVi) "Lịch sử" else "History", colors.indigoAccent)
                    }
                    if (previewData.expenseTags.isNotEmpty() || previewData.odoCheckpoints.isNotEmpty() || previewData.recordTaskCrossRefs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isVi) {
                                "${previewData.expenseTags.size} Tag • ${previewData.expenseLabels.size} Nhãn phụ • ${previewData.odoCheckpoints.size} Checkpoint ODO • ${previewData.recordTaskCrossRefs.size} liên kết"
                            } else {
                                "${previewData.expenseTags.size} Tags • ${previewData.expenseLabels.size} Labels • ${previewData.odoCheckpoints.size} ODO Checkpoints • ${previewData.recordTaskCrossRefs.size} links"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (previewData.attachmentUriCount > 0) {
                Surface(
                    shape = AppUiTokens.InputShape,
                    color = colors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = LucideIcons.AlertTriangle,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVi) {
                                "Tệp sao lưu có ${previewData.attachmentUriCount} bản ghi gắn đường dẫn tệp/ảnh cục bộ. Các tệp đính kèm không được nhúng vào JSON nên có thể không mở được trên thiết bị khác."
                            } else {
                                "Backup has ${previewData.attachmentUriCount} records referencing local files/photos. Attachments are not embedded in JSON and may not open on another device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            DialogSectionLabel(title = if (isVi) "Chế độ nhập dữ liệu" else "Import Mode")

            ImportModeOptionCard(
                selected = replaceExisting,
                title = if (isVi) "Khôi phục thay thế (Khuyên dùng)" else "Replace Existing (Recommended)",
                subtitle = if (isVi) {
                    "Xoá dữ liệu mẫu mặc định, nạp nguyên bản từ tệp & tự đồng bộ lịch bảo dưỡng."
                } else {
                    "Replaces current local data with backup contents and syncs maintenance schedules."
                },
                onClick = { replaceExisting = true }
            )
            ImportModeOptionCard(
                selected = !replaceExisting,
                title = if (isVi) "Gộp vào dữ liệu hiện tại" else "Merge with Existing Data",
                subtitle = if (isVi) {
                    "Giữ xe/lịch sử hiện có và cập nhật thêm từ tệp sao lưu."
                } else {
                    "Keeps existing vehicles/records and merges items from the backup."
                },
                onClick = { replaceExisting = false }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(AppUiTokens.ChipShape)
                    .clickable { addMissingDefaults = !addMissingDefaults }
                    .padding(vertical = 2.dp)
            ) {
                Checkbox(
                    checked = addMissingDefaults,
                    onCheckedChange = { addMissingDefaults = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accentBlue,
                        checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                        uncheckedColor = colors.textTertiary
                    )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isVi) "Bổ sung mục còn thiếu nếu chưa có" else "Add missing default care items",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (isVi) "Bảo hiểm, Đăng kiểm, Lọc gió điều hòa, Ắc quy, Lốp..." else "Insurance, Inspection, Cabin Filter, Battery, Tires...",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupStatColumn(
    text: String,
    label: String,
    color: Color
) {
    val colors = MaterialTheme.carCareColors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ImportModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = if (selected) {
            colors.primaryContainer.copy(alpha = if (colors.isDark) 0.45f else 0.35f)
        } else {
            colors.surfaceSecondary
        },
        border = if (selected) {
            BorderStroke(1.3.dp, colors.accentBlue.copy(alpha = 0.72f))
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = colors.accentBlue,
                    unselectedColor = colors.textTertiary
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}
