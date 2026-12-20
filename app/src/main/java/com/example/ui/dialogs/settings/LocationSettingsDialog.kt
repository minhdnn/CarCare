package com.example.ui.dialogs.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LocationCatalog
import com.example.data.model.LocationCategory
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.LucideIcons
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.carCareColors

@Composable
fun LocationSettingsDialog(
    catalog: LocationCatalog,
    initialCategory: LocationCategory = LocationCategory.GAS_STATION,
    onAddLocation: (LocationCategory, String) -> Unit,
    onRemoveLocation: (LocationCategory, String) -> Unit,
    onSetDefaultLocation: (LocationCategory, String) -> Unit,
    onResetCategory: (LocationCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var newLocationInput by remember { mutableStateOf("") }

    val categoryConfig = catalog.configFor(selectedCategory)
    val categoryAccent = if (selectedCategory == LocationCategory.EV_CHARGER) colors.mint else colors.accentBlue
    val isDuplicate = remember(newLocationInput, categoryConfig.items) {
        val trimmed = newLocationInput.trim()
        trimmed.isNotEmpty() && categoryConfig.items.any { it.equals(trimmed, ignoreCase = true) }
    }

    fun submitNewLocation() {
        val trimmed = newLocationInput.trim()
        if (trimmed.isNotEmpty() && !isDuplicate) {
            onAddLocation(selectedCategory, trimmed)
            newLocationInput = ""
        }
    }

    CarCareDialogFrame(
        title = strings.locationsDialogTitle,
        subtitle = strings.locationsDialogSubtitle,
        headerIconKey = "location",
        headerCustomIcon = LucideIcons.MapPin,
        headerAccentColor = colors.mint,
        closeTestTag = "btn_close_location_dialog_x",
        scrollableBody = false,
        onDismiss = onDismiss,
        customFooter = {
            Button(
                onClick = onDismiss,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = carCareButtonContentColor(colors.accentBlue)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_close_location_settings")
            ) {
                Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.done, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Category selector
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LocationCategory.entries.toList()) { category ->
                    val label = when (category) {
                        LocationCategory.GAS_STATION -> strings.locationTabGas
                        LocationCategory.EV_CHARGER -> strings.locationTabEv
                        LocationCategory.SERVICE_REPAIR -> strings.locationTabService
                        LocationCategory.CAR_CARE_OTHER -> strings.locationTabCare
                    }
                    QuickChoicePill(
                        label = label,
                        selected = selectedCategory == category,
                        accentColor = if (category == LocationCategory.EV_CHARGER) colors.mint else colors.accentBlue,
                        onClick = {
                            selectedCategory = category
                            newLocationInput = ""
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("location_cat_${category.key.lowercase()}")
                    )
                }
            }

            // Add location bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newLocationInput,
                    onValueChange = { newLocationInput = it },
                    placeholder = {
                        Text(
                            text = strings.locationAddPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (selectedCategory) {
                                LocationCategory.EV_CHARGER -> LucideIcons.Zap
                                LocationCategory.GAS_STATION -> LucideIcons.Fuel
                                LocationCategory.SERVICE_REPAIR -> LucideIcons.Wrench
                                LocationCategory.CAR_CARE_OTHER -> LucideIcons.Sparkles
                            },
                            contentDescription = null,
                            tint = categoryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    isError = isDuplicate,
                    supportingText = if (isDuplicate) {
                        {
                            Text(
                                text = if (strings.isVietnamese()) "Địa điểm này đã có trong danh sách" else "Location already exists",
                                color = colors.racingRed
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNewLocation() }),
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_add_location")
                )
                FilledTonalButton(
                    onClick = { submitNewLocation() },
                    enabled = newLocationInput.trim().isNotEmpty() && !isDuplicate,
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = categoryAccent.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                        contentColor = categoryAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("btn_add_location")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.locationAddBtn, fontWeight = FontWeight.Bold)
                }
            }

            // No-default (Leave blank) selector card
            val isBlankDefault = categoryConfig.defaultLocation.isBlank()
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = if (isBlankDefault) {
                    colors.mint.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                } else {
                    colors.surfaceSecondary
                },
                border = if (isBlankDefault) {
                    BorderStroke(1.25.dp, colors.mint.copy(alpha = 0.65f))
                } else {
                    appCardBorder(colors.subtleDivider)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppUiTokens.InnerCardShape)
                    .clickable { onSetDefaultLocation(selectedCategory, "") }
                    .testTag("btn_location_no_default_${selectedCategory.key.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isBlankDefault) LucideIcons.CheckCircle2 else LucideIcons.MapPin,
                        contentDescription = null,
                        tint = if (isBlankDefault) colors.mint else colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.locationNoDefaultLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isBlankDefault) colors.mint else colors.textPrimary
                        )
                        Text(
                            text = strings.locationNoDefaultDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isBlankDefault) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.mint.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
                        ) {
                            Text(
                                text = strings.locationDefaultBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.mint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.subtleDivider)

            // List of configured locations
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (categoryConfig.items.isEmpty()) {
                    item {
                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = colors.surfaceSecondary,
                            border = appCardBorder(colors.subtleDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.locationEmptyCategory,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = categoryConfig.items,
                        key = { _, item -> "${selectedCategory.key}_$item" }
                    ) { index, item ->
                        val isDefault = categoryConfig.defaultLocation.equals(item, ignoreCase = true)
                        Surface(
                            shape = AppUiTokens.InnerCardShape,
                            color = if (isDefault) {
                                categoryAccent.copy(alpha = if (colors.isDark) 0.14f else 0.09f)
                            } else {
                                colors.surfaceSecondary
                            },
                            border = if (isDefault) {
                                BorderStroke(1.25.dp, categoryAccent.copy(alpha = 0.65f))
                            } else {
                                appCardBorder(colors.subtleDivider)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("location_row_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isDefault) {
                                        categoryAccent.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
                                    } else {
                                        colors.surfacePrimary
                                    },
                                    border = if (isDefault) {
                                        BorderStroke(1.dp, categoryAccent.copy(alpha = 0.55f))
                                    } else {
                                        appCardBorder(colors.outline.copy(alpha = 0.7f))
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (isDefault) {
                                                onSetDefaultLocation(selectedCategory, "")
                                            } else {
                                                onSetDefaultLocation(selectedCategory, item)
                                            }
                                        }
                                        .testTag("btn_location_default_$index")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        if (isDefault) {
                                            Icon(
                                                imageVector = LucideIcons.Check,
                                                contentDescription = null,
                                                tint = categoryAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isDefault) strings.locationDefaultBadge else strings.locationSetDefaultBtn,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isDefault) categoryAccent else colors.textSecondary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onRemoveLocation(selectedCategory, item) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_location_delete_$index")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = "${strings.delete} $item",
                                        tint = colors.racingRed,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reset category defaults button
            TextButton(
                onClick = { onResetCategory(selectedCategory) },
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
                    .testTag("btn_location_reset_category")
            ) {
                Icon(
                    imageVector = LucideIcons.RotateCcw,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.locationResetCategoryBtn,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}
