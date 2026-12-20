package com.example.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(
    initialTimestamp: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialTimestamp)
    val pickerColors = DatePickerDefaults.colors(
        containerColor = colors.surfacePrimary,
        titleContentColor = colors.textSecondary,
        headlineContentColor = colors.textPrimary,
        weekdayContentColor = colors.textTertiary,
        subheadContentColor = colors.textSecondary,
        navigationContentColor = colors.textPrimary,
        yearContentColor = colors.textSecondary,
        currentYearContentColor = colors.accentBlue,
        selectedYearContentColor = carCareButtonContentColor(colors.accentBlue),
        selectedYearContainerColor = colors.accentBlue,
        dayContentColor = colors.textPrimary,
        selectedDayContentColor = carCareButtonContentColor(colors.accentBlue),
        selectedDayContainerColor = colors.accentBlue,
        todayContentColor = colors.accentBlue,
        todayDateBorderColor = colors.accentBlue,
        dividerColor = colors.subtleDivider
    )

    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = AppUiTokens.DialogShape,
        colors = pickerColors,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: initialTimestamp
                    onDateSelected(millis)
                    onDismiss()
                }
            ) {
                Text(if (isVi) "Chọn ngày" else "Select", fontWeight = FontWeight.Bold, color = colors.accentBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        }
    ) {
        DatePicker(state = datePickerState, colors = pickerColors)
    }
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    CarCareDialogFrame(
        title = title,
        headerIconKey = "alert",
        headerCustomIcon = LucideIcons.Trash2,
        headerAccentColor = colors.racingRed,
        dismissLabel = if (strings.isVietnamese()) "Giữ lại" else "Keep",
        confirmLabel = strings.delete,
        confirmIcon = LucideIcons.Trash2,
        confirmColor = colors.racingRed,
        confirmTestTag = "confirm_delete_btn",
        onDismiss = onDismiss,
        onConfirm = {
            onConfirm()
            onDismiss()
        }
    ) {
        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.errorContainer.copy(alpha = if (colors.isDark) 0.55f else 0.78f),
            border = appCardBorder(colors.racingRed.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun ScreenTopHeader(
    title: String,
    subtitle: String,
    onOpenGarageSettings: () -> Unit,
    modifier: Modifier = Modifier,
    actionButton: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (actionButton != null) {
                actionButton()
            }
            IconButton(
                onClick = onOpenGarageSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_open_garage_settings")
            ) {
                Surface(
                    shape = AppUiTokens.ButtonShape,
                    color = colors.surfacePrimary,
                    border = appCardBorder(colors.outline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val strings = LocalAppStrings.current
                        Icon(
                            imageVector = LucideIcons.Settings,
                            contentDescription = strings.garageAndSettingsTitle,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment_tab"
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = colors.surfaceSecondary,
        border = appCardBorder(colors.subtleDivider),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                Surface(
                    shape = AppUiTokens.ChipShape,
                    color = if (isSelected) {
                        if (colors.isDark) colors.surfaceElevated else colors.surfacePrimary
                    } else {
                        Color.Transparent
                    },
                    border = if (isSelected) appCardBorder(colors.outline) else null,
                    shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(AppUiTokens.ChipShape)
                        .clickable { onTabSelected(index) }
                        .testTag("${testTagPrefix}_$index")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.accentBlue else colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VehiclePlateBadge(
    plateNumber: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val resolvedAccent = accentColor.adaptiveAccent(colors.isDark)
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = resolvedAccent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
        border = BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = plateNumber.ifBlank { if (strings.isVietnamese()) "CHƯA CÓ BS" else "NO PLATE" },
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = resolvedAccent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AppUiTokens.CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surfacePrimary),
        border = appCardBorder(colors.subtleDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.primaryContainer.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onCtaClick,
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBlue,
                        contentColor = carCareButtonContentColor(colors.accentBlue)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ServiceLocationSelector(
    locationValue: String,
    onLocationChange: (String) -> Unit,
    label: String? = null,
    locations: List<String>? = null,
    accentColor: Color? = null,
    allowBlankSelection: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    val locationCatalog = com.example.data.model.LocalLocationCatalog.current
    val resolvedAccent = accentColor ?: colors.accentBlue
    val resolvedLabel = label ?: if (isVi) "Nơi bảo dưỡng / thực hiện" else "Service Location"
    val catalogLocations = remember(locations, locationCatalog) {
        (locations ?: locationCatalog.locationsFor(com.example.data.model.LocationCategory.SERVICE_REPAIR))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    var isCustomMode by remember {
        mutableStateOf(
            locationValue.isNotBlank() &&
                catalogLocations.none { it.equals(locationValue.trim(), ignoreCase = true) }
        )
    }
    var customText by remember {
        mutableStateOf(
            if (isCustomMode) locationValue else ""
        )
    }

    // Synchronize if caller updates locationValue externally (e.g., category/combo switch)
    androidx.compose.runtime.LaunchedEffect(locationValue, catalogLocations) {
        val trimmed = locationValue.trim()
        when {
            trimmed.isEmpty() -> {
                if (customText.isNotEmpty()) {
                    customText = ""
                }
            }
            catalogLocations.any { it.equals(trimmed, ignoreCase = true) } -> {
                isCustomMode = false
            }
            else -> {
                isCustomMode = true
                if (customText != locationValue) {
                    customText = locationValue
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = resolvedLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = resolvedAccent
        )
        Spacer(modifier = Modifier.height(6.dp))
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(catalogLocations.size) { index ->
                val loc = catalogLocations[index]
                val isSelected = !isCustomMode && locationValue.trim().equals(loc, ignoreCase = true)
                QuickChoicePill(
                    label = loc,
                    selected = isSelected,
                    accentColor = resolvedAccent,
                    onClick = {
                        isCustomMode = false
                        onLocationChange(loc)
                    },
                    modifier = Modifier.testTag("loc_chip_preset_$index")
                )
            }
            item {
                QuickChoicePill(
                    label = strings.locationCustomOption,
                    selected = isCustomMode,
                    accentColor = resolvedAccent,
                    onClick = {
                        isCustomMode = true
                        if (catalogLocations.any { it.equals(locationValue.trim(), ignoreCase = true) }) {
                            customText = ""
                            onLocationChange("")
                        } else {
                            customText = locationValue
                            onLocationChange(customText)
                        }
                    },
                    modifier = Modifier.testTag("loc_chip_custom")
                )
            }
            if (allowBlankSelection) {
                item {
                    val isBlankSelected = !isCustomMode && locationValue.isBlank()
                    QuickChoicePill(
                        label = strings.locationBlankOption,
                        selected = isBlankSelected,
                        accentColor = resolvedAccent,
                        onClick = {
                            isCustomMode = false
                            customText = ""
                            onLocationChange("")
                        },
                        modifier = Modifier.testTag("loc_chip_blank")
                    )
                }
            }
        }
        if (isCustomMode) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customText,
                onValueChange = {
                    customText = it
                    onLocationChange(it)
                },
                label = { Text(if (isVi) "Tên địa điểm tùy chỉnh" else "Custom Location Name") },
                placeholder = { Text(if (isVi) "Ví dụ: Gara Minh Phát, Trạm sạc..." else "e.g. Downtown Auto, Supercharger...") },
                leadingIcon = {
                    Icon(
                        imageVector = LucideIcons.MapPin,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_location_input")
            )
        }
    }
}

/**
 * Compact single-line search bar that keeps a consistent 48dp height across all screen sizes and
 * system font scales by clamping placeholder text to a single line with ellipsis.
 */
@Composable
fun CompactSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    shape: Shape = AppUiTokens.InnerCardShape,
    containerColor: Color = MaterialTheme.carCareColors.inputSurface,
    unfocusedBorderColor: Color = MaterialTheme.carCareColors.outline,
    focusedBorderColor: Color = MaterialTheme.carCareColors.accentBlue
) {
    val colors = MaterialTheme.carCareColors
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current

    val activeBorder = when {
        isFocused -> BorderStroke(1.25.dp, focusedBorderColor)
        unfocusedBorderColor != Color.Transparent -> BorderStroke(1.dp, unfocusedBorderColor)
        else -> null
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = activeBorder,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 14.dp, end = if (value.isNotEmpty()) 2.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = LucideIcons.Search,
                contentDescription = null,
                tint = if (isFocused) focusedBorderColor else colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                maxLines = 1,
                interactionSource = interactionSource,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.accentBlue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
                    .let { base -> if (inputTestTag != null) base.testTag(inputTestTag) else base },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    val isVi = LocalAppStrings.current.isVietnamese()
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = if (isVi) "Xoá từ khoá" else "Clear search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Strips any non-digit characters (including '.', ',', '-', spaces) so VND inputs accept integer
 * digits only and never allow fractional decimals.
 */
fun sanitizeVndDigits(raw: String): String = raw.filter { it.isDigit() }

/**
 * Sanitizes monetary input: integer digits only when [allowDecimals] is false (e.g., VND/JPY),
 * or digits with at most one decimal dot when [allowDecimals] is true (e.g., USD/EUR/GBP).
 */
fun sanitizeMoneyInput(raw: String, allowDecimals: Boolean): String {
    if (!allowDecimals) return sanitizeVndDigits(raw)
    val normalized = FormatUtils.normalizeDecimalNumberString(raw.trim().removePrefix("-"))
    if (normalized.isEmpty()) return ""
    val dotIndex = normalized.indexOf('.')
    if (dotIndex < 0) return normalized
    val intPart = normalized.substring(0, dotIndex)
    val fracPart = normalized.substring(dotIndex + 1).take(2)
    return "$intPart.$fracPart"
}

fun formatMoneyInputValue(amount: Double, allowDecimals: Boolean): String {
    if (amount <= 0.0) return ""
    if (!allowDecimals) return kotlin.math.round(amount).toLong().toString()
    val rounded = kotlin.math.round(amount).toLong()
    return if (kotlin.math.abs(amount - rounded.toDouble()) < 0.005) {
        rounded.toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", amount)
    }
}

fun parseMoneyInput(raw: String): Double =
    FormatUtils.normalizeDecimalNumberString(raw).toDoubleOrNull() ?: 0.0

/**
 * Displays integer VND amounts and unit prices with '.' thousand separators (e.g. 600.000) while
 * keeping raw state as pure digits for parsing and calculations.
 */
class ThousandSeparatorVisualTransformation(
    private val separator: Char = '.'
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty() || original.any { !it.isDigit() }) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val len = original.length
        val sb = StringBuilder(len + len / 3)
        val origToTrans = IntArray(len + 1)
        val transToOrigList = ArrayList<Int>(len + len / 3 + 1)

        for (i in 0 until len) {
            if (i > 0 && (len - i) % 3 == 0) {
                transToOrigList.add(i)
                sb.append(separator)
            }
            origToTrans[i] = sb.length
            transToOrigList.add(i)
            sb.append(original[i])
        }
        origToTrans[len] = sb.length
        transToOrigList.add(len)

        val formatted = sb.toString()
        val transToOrig = transToOrigList.toIntArray()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, len)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

fun sanitizeIntegerDigits(raw: String): String = raw.filter { it.isDigit() }

/**
 * Displays decimal numeric strings stored canonically with '.' (e.g. "1234.56") using the user's
 * chosen thousands and decimal separators (e.g. "1.234,56" or "1,234.56") with exact cursor mapping.
 */
class DecimalNumberVisualTransformation(
    private val thousandsSeparator: Char = ',',
    private val decimalSeparator: Char = '.'
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val dotIndex = original.indexOf('.')
        if (dotIndex >= 0 && original.indexOf('.', dotIndex + 1) >= 0) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        for (i in original.indices) {
            val ch = original[i]
            if (!ch.isDigit() && i != dotIndex) {
                return TransformedText(text, OffsetMapping.Identity)
            }
        }

        val len = original.length
        val intLen = if (dotIndex >= 0) dotIndex else len
        val sb = StringBuilder(len + intLen / 3)
        val origToTrans = IntArray(len + 1)
        val transToOrigList = ArrayList<Int>(len + intLen / 3 + 1)

        for (i in 0 until intLen) {
            if (i > 0 && (intLen - i) % 3 == 0) {
                transToOrigList.add(i)
                sb.append(thousandsSeparator)
            }
            origToTrans[i] = sb.length
            transToOrigList.add(i)
            sb.append(original[i])
        }

        if (dotIndex >= 0) {
            origToTrans[dotIndex] = sb.length
            transToOrigList.add(dotIndex)
            sb.append(decimalSeparator)
            for (i in dotIndex + 1 until len) {
                origToTrans[i] = sb.length
                transToOrigList.add(i)
                sb.append(original[i])
            }
        }

        origToTrans[len] = sb.length
        transToOrigList.add(len)

        val formatted = sb.toString()
        val transToOrig = transToOrigList.toIntArray()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, len)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
fun rememberOdoVisualTransformation(): VisualTransformation {
    val unitConfig = com.example.ui.i18n.LocalVehicleUnitConfig.current
    val language = com.example.ui.i18n.LocalAppLanguage.current
    val numberFormat = com.example.ui.i18n.LocalNumberFormatPattern.current
    val (thousandsSep, _) = FormatUtils.resolveSeparators(unitConfig, language, numberFormat)
    return remember(thousandsSep) { ThousandSeparatorVisualTransformation(thousandsSep) }
}

@Composable
fun rememberMoneyVisualTransformation(allowDecimals: Boolean): VisualTransformation {
    val unitConfig = com.example.ui.i18n.LocalVehicleUnitConfig.current
    val language = com.example.ui.i18n.LocalAppLanguage.current
    val numberFormat = com.example.ui.i18n.LocalNumberFormatPattern.current
    val (thousandsSep, decimalSep) = FormatUtils.resolveSeparators(unitConfig, language, numberFormat)
    return remember(allowDecimals, thousandsSep, decimalSep) {
        if (allowDecimals) {
            DecimalNumberVisualTransformation(thousandsSep, decimalSep)
        } else {
            ThousandSeparatorVisualTransformation(thousandsSep)
        }
    }
}

data class SelectionSheetOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val accentColor: Color? = null,
    val selected: Boolean = false,
    val testTag: String? = null,
    val trailingIcon: ImageVector? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectionBottomSheet(
    title: String,
    options: List<SelectionSheetOption<T>>,
    onSelect: (SelectionSheetOption<T>) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    backLabel: String? = null,
    backTestTag: String? = null
) {
    val colors = MaterialTheme.carCareColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = AppUiTokens.SheetShape,
        containerColor = colors.surfacePrimary,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.30f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }
    ) {
        if (onBackClick != null) {
            BackHandler(onBack = onBackClick)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .then(if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier)
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronLeft,
                            contentDescription = backLabel ?: title,
                            tint = colors.accentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { option ->
                    val optionAccent = option.accentColor ?: colors.accentBlue
                    val containerColor = if (option.selected) {
                        optionAccent.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                    } else {
                        colors.surfaceSecondary
                    }
                    Surface(
                        shape = AppUiTokens.InnerCardShape,
                        color = containerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(AppUiTokens.InnerCardShape)
                            .clickable { onSelect(option) }
                            .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (option.icon != null) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (option.selected) {
                                                optionAccent.copy(alpha = if (colors.isDark) 0.22f else 0.16f)
                                            } else {
                                                colors.surfacePrimary
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = if (option.selected) optionAccent else colors.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (option.selected) optionAccent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!option.subtitle.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val endIcon = option.trailingIcon ?: if (option.selected) LucideIcons.Check else null
                            if (endIcon != null) {
                                Icon(
                                    imageVector = endIcon,
                                    contentDescription = null,
                                    tint = if (option.selected) optionAccent else colors.textTertiary,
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
