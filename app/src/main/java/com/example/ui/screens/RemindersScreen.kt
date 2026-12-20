package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MaintenanceTodoNote
import com.example.data.model.MaintenanceTodoTrashPolicy
import com.example.ui.common.AppUiTokens
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.LucideIcons
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.carCareColors
import java.util.Locale

internal fun capitalizeLeadingLetter(text: String): String {
    if (text.isEmpty()) return text
    val firstNonWhitespaceIndex = text.indexOfFirst { !it.isWhitespace() }
    if (firstNonWhitespaceIndex == -1) return text
    val ch = text[firstNonWhitespaceIndex]
    if (!ch.isLowerCase()) return text
    val upper = ch.titlecase(Locale.getDefault())
    return buildString(text.length + upper.length - 1) {
        append(text, 0, firstNonWhitespaceIndex)
        append(upper)
        append(text, firstNonWhitespaceIndex + 1, text.length)
    }
}

@Composable
fun RemindersScreen(
    notes: List<MaintenanceTodoNote>,
    onAddNote: (String) -> Unit,
    onToggleNote: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var showTrash by remember { mutableStateOf(false) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }

    val activeNotes = remember(notes) {
        notes.filterNot { MaintenanceTodoTrashPolicy.isInTrash(it) }
            .sortedByDescending { it.createdAt }
    }
    val trashedNotes = remember(notes) {
        notes.filter { MaintenanceTodoTrashPolicy.isInTrash(it) }
            .sortedByDescending { it.trashedAt ?: it.createdAt }
    }

    LaunchedEffect(trashedNotes.size) {
        if (trashedNotes.isEmpty()) showTrash = false
    }

    BackHandler(enabled = showTrash) {
        showTrash = false
    }

    val submitDraft = {
        val clean = capitalizeLeadingLetter(draftText.trim())
        if (clean.isNotEmpty()) {
            onAddNote(clean)
            draftText = ""
        }
    }

    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Slim standalone header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isVi) "Nhắc nhở bảo dưỡng tới" else "Upcoming Service Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (activeNotes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${activeNotes.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            if (trashedNotes.isNotEmpty()) {
                Surface(
                    shape = AppUiTokens.ChipShape,
                    color = if (showTrash) colors.accentBlue.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                    else colors.surfacePrimary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(AppUiTokens.ChipShape)
                        .clickable { showTrash = !showTrash }
                        .testTag("btn_toggle_trash_top")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Trash2,
                            contentDescription = if (isVi) "Thùng rác" else "Trash",
                            tint = if (showTrash) colors.accentBlue else colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isVi) "Thùng rác (${trashedNotes.size})" else "Trash (${trashedNotes.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showTrash) colors.accentBlue else colors.textSecondary
                        )
                    }
                }
            }
        }

        // Flat soft-rounded note input box + Add button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = AppUiTokens.InputShape,
                color = colors.surfacePrimary,
                shadowElevation = if (colors.isDark) 0.dp else 0.5.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp)
                ) {
                    if (draftText.isEmpty()) {
                        Text(
                            text = strings.dashAddNotePlaceholder,
                            fontSize = 14.sp,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        ),
                        cursorBrush = SolidColor(colors.accentBlue),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_reminder_note")
                    )
                }
            }

            val canAdd = draftText.isNotBlank()
            val addContainer = if (canAdd) colors.accentBlue else colors.surfacePrimary
            val addTint = if (canAdd) carCareButtonContentColor(colors.accentBlue) else colors.textSecondary
            Surface(
                shape = AppUiTokens.InputShape,
                color = addContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .widthIn(min = 48.dp)
                    .clip(AppUiTokens.InputShape)
                    .clickable(enabled = canAdd) { submitDraft() }
                    .testTag("btn_add_reminder_note")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Plus,
                        contentDescription = if (isVi) "Thêm ghi chú" else "Add note",
                        tint = addTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Clean Checklist + Collapsible Trash (30-day auto-delete)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeNotes.isEmpty() && trashedNotes.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isVi) "Chưa có ghi chú nào. Nhập việc cần làm ở trên." else "No notes yet. Add a task above.",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                if (activeNotes.isEmpty()) {
                    item {
                        Text(
                            text = if (isVi) "Đã xong hết việc cần làm!" else "All caught up!",
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                } else {
                    items(activeNotes, key = { it.id }) { note ->
                        CompactChecklistRow(
                            text = note.content,
                            checked = false,
                            trailingMeta = null,
                            onCheckToggle = { onToggleNote(note.id) },
                            onDeleteClick = { onMoveToTrash(note.id) },
                            deleteDescription = if (isVi) "Chuyển vào thùng rác" else "Move to trash",
                            rowTag = "note_row_${note.id}"
                        )
                    }
                }

                if (trashedNotes.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = colors.surfaceSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(AppUiTokens.InnerCardShape)
                                .clickable { showTrash = !showTrash }
                                .testTag("btn_toggle_trash_section")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isVi) {
                                            "Thùng rác (${trashedNotes.size}) • Tự xoá sau 30 ngày"
                                        } else {
                                            "Trash (${trashedNotes.size}) • Auto-deletes after 30d"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (showTrash) {
                                        Text(
                                            text = if (isVi) "Xoá hết" else "Empty",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.racingRed,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { confirmEmptyTrash = true }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                .testTag("btn_empty_trash")
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showTrash) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showTrash) {
                        items(trashedNotes, key = { "trash_${it.id}" }) { note ->
                            val daysLeft = MaintenanceTodoTrashPolicy.remainingDays(note)
                            CompactChecklistRow(
                                text = note.content,
                                checked = true,
                                trailingMeta = if (isVi) "${daysLeft}n" else "${daysLeft}d",
                                onCheckToggle = { onToggleNote(note.id) },
                                onDeleteClick = { onDeletePermanently(note.id) },
                                deleteDescription = strings.cleanupDeleteForeverBtn,
                                rowTag = "trash_row_${note.id}"
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmEmptyTrash) {
        DeleteConfirmDialog(
            title = if (isVi) "Dọn sạch thùng rác?" else "Empty trash?",
            message = if (isVi) {
                "Xoá vĩnh viễn toàn bộ ${trashedNotes.size} ghi chú trong thùng rác? Hành động này không thể hoàn tác."
            } else {
                "Permanently delete all ${trashedNotes.size} notes in trash? This action cannot be undone."
            },
            onConfirm = onEmptyTrash,
            onDismiss = { confirmEmptyTrash = false }
        )
    }
}

@Composable
private fun CompactChecklistRow(
    text: String,
    checked: Boolean,
    trailingMeta: String?,
    onCheckToggle: () -> Unit,
    onDeleteClick: () -> Unit,
    deleteDescription: String,
    rowTag: String
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = if (checked) {
            colors.surfaceSecondary.copy(alpha = 0.7f)
        } else {
            colors.surfacePrimary
        },
        shadowElevation = if (!checked && !colors.isDark) 0.75.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onCheckToggle)
            .testTag(rowTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
        ) {
            // Compact check box graphic inside comfortable tap area
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (checked) colors.accentBlue
                            else Color.Transparent
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (checked) colors.accentBlue
                            else colors.textSecondary.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(5.dp)
                        )
                ) {
                    if (checked) {
                        val isVi = LocalAppStrings.current.isVietnamese()
                        Icon(
                            imageVector = LucideIcons.Check,
                            contentDescription = if (isVi) "Đã hoàn thành" else "Completed",
                            tint = carCareButtonContentColor(colors.accentBlue),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = text,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Normal,
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (checked) colors.textTertiary else colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (trailingMeta != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = trailingMeta,
                    fontSize = 11.sp,
                    color = colors.textSecondary
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDeleteClick)
            ) {
                Icon(
                    imageVector = LucideIcons.Trash2,
                    contentDescription = deleteDescription,
                    tint = colors.textSecondary.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
