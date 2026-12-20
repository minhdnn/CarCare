package com.example.ui.dialogs.vehicle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.DistanceUnit
import com.example.data.model.Vehicle
import com.example.data.model.VehiclePowertrain
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import com.example.domain.VehicleNameValidator
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.LucideIcons
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.FormatUtils
import com.example.ui.common.ThousandSeparatorVisualTransformation
import com.example.ui.common.sanitizeIntegerDigits
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalNumberFormatPattern
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

val VehicleColorOptions = listOf(
    0xFF0066CC, // Cobalt Blue
    0xFFE11D48, // RS Red
    0xFF059669, // Emerald
    0xFFD97706, // Amber
    0xFF4F46E5, // Indigo
    0xFF0F172A, // Obsidian
    0xFF64748B, // Silver
    0xFF0891B2  // Cyan
)

private fun pickDistinctVehicleColor(existingVehicles: List<Vehicle>): Long {
    val usedColors = existingVehicles.map { it.colorHex }.toSet()
    val firstUnused = VehicleColorOptions.firstOrNull { it !in usedColors }
    if (firstUnused != null) return firstUnused
    val counts = existingVehicles.groupingBy { it.colorHex }.eachCount()
    return VehicleColorOptions.minByOrNull { counts[it] ?: 0 } ?: VehicleColorOptions.first()
}

val FuelTypeOptions = listOf(
    "Xăng RON 95",
    "Xăng E5",
    "Dầu Diesel",
    "Điện EV"
)

@Composable
fun AddVehicleDialog(
    vehicleToEdit: Vehicle?,
    existingVehicles: List<Vehicle> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Vehicle) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isVi = strings.isVietnamese()
    val isCreatingNew = vehicleToEdit == null

    var name by remember { mutableStateOf(vehicleToEdit?.name ?: "") }
    var plate by remember { mutableStateOf(vehicleToEdit?.plateNumber ?: "") }
    var brand by remember { mutableStateOf(vehicleToEdit?.brand ?: "") }
    var model by remember { mutableStateOf(vehicleToEdit?.model ?: "") }
    var yearText by remember { mutableStateOf(vehicleToEdit?.year?.toString() ?: "2023") }
    var odoText by remember { mutableStateOf(vehicleToEdit?.currentOdo?.toString() ?: "10000") }
    var transmission by remember { mutableStateOf(vehicleToEdit?.transmission ?: "CVT") }
    var engineSpec by remember { mutableStateOf(vehicleToEdit?.engineSpec ?: "") }
    var tankCapText by remember { mutableStateOf(vehicleToEdit?.tankCapacityLiters?.toString() ?: "40.0") }
    var selectedFuel by remember { mutableStateOf(vehicleToEdit?.fuelType ?: "Xăng RON 95") }
    var selectedColor by remember(vehicleToEdit?.id) {
        mutableStateOf(vehicleToEdit?.colorHex ?: pickDistinctVehicleColor(existingVehicles))
    }
    var isDefault by remember { mutableStateOf(vehicleToEdit?.isDefault ?: false) }
    var note by remember { mutableStateOf(vehicleToEdit?.note ?: "") }
    var showTechSpecs by remember { mutableStateOf(false) }

    var selectedPowertrain by remember(vehicleToEdit?.id) {
        mutableStateOf(
            if (vehicleToEdit?.isElectric() == true) VehiclePowertrain.EV
            else VehiclePowertrain.fromCode(vehicleToEdit?.powertrain)
        )
    }
    var selectedCurrency by remember(vehicleToEdit?.id) {
        mutableStateOf(CurrencyOption.fromCode(vehicleToEdit?.currencyCode))
    }
    var selectedDistance by remember(vehicleToEdit?.id) {
        mutableStateOf(DistanceUnit.fromCode(vehicleToEdit?.distanceUnit))
    }
    var selectedVolume by remember(vehicleToEdit?.id) {
        mutableStateOf(
            if (selectedPowertrain == VehiclePowertrain.EV) VolumeUnit.KWH
            else VolumeUnit.fromCode(vehicleToEdit?.volumeUnit)
        )
    }

    val isElectric = selectedPowertrain == VehiclePowertrain.EV
    val activeUnitConfig = VehicleUnitConfig(selectedCurrency, selectedDistance, selectedVolume, selectedPowertrain)

    var nameTouched by remember { mutableStateOf(false) }
    var yearTouched by remember { mutableStateOf(false) }
    var odoTouched by remember { mutableStateOf(false) }
    var tankTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val colors = MaterialTheme.carCareColors
    val accentColor = Color(selectedColor).adaptiveAccent(colors.isDark)

    val isDuplicateName = remember(name, existingVehicles, vehicleToEdit?.id) {
        VehicleNameValidator.isDuplicateName(
            candidateName = name,
            existingVehicles = existingVehicles,
            excludingVehicleId = vehicleToEdit?.id ?: 0L
        )
    }
    val nameError = when {
        isDuplicateName -> if (isVi) "Tên xe này đã tồn tại trong gara" else "Vehicle name already exists in garage"
        name.isBlank() && (nameTouched || attemptedSubmit) -> if (isVi) "Vui lòng nhập tên xe" else "Please enter a vehicle name"
        else -> null
    }
    val parsedYear = yearText.toIntOrNull()
    val yearInvalid = parsedYear == null || parsedYear !in 1900..2100
    val yearError = if (yearInvalid && (yearTouched || attemptedSubmit)) {
        if (isVi) "Năm SX từ 1900–2100" else "Year must be 1900–2100"
    } else null

    val parsedOdo = odoText.toIntOrNull()
    val odoInvalid = odoText.isBlank() || parsedOdo == null || parsedOdo < 0
    val odoError = if (odoInvalid && (odoTouched || attemptedSubmit)) {
        if (isVi) "Vui lòng nhập số ODO hiện tại" else "Please enter current ODO"
    } else null

    val sanitizedTank = tankCapText.replace(",", ".").trim()
    val parsedTank = if (sanitizedTank.isBlank()) null else sanitizedTank.toDoubleOrNull()
    val tankInvalid = sanitizedTank.isNotBlank() && (parsedTank == null || parsedTank <= 0.0)
    val tankError = if (tankInvalid && (tankTouched || attemptedSubmit)) {
        if (isVi) "Nhập giá trị > 0" else "Enter a value > 0"
    } else null

    val hasValidationErrors = name.isBlank() || isDuplicateName || yearInvalid || odoInvalid || tankInvalid
    val confirmEnabled = !isDuplicateName

    CarCareDialogFrame(
        title = if (isCreatingNew) strings.addVehicleTitle else strings.editVehicleTitle,
        subtitle = if (plate.isNotBlank()) plate else strings.vehicleDialogSubtitleFallback,
        headerIconKey = "car",
        headerCustomIcon = LucideIcons.Car,
        headerAccentColor = accentColor,
        dismissLabel = strings.cancel,
        confirmLabel = strings.saveVehicleBtn,
        confirmColor = accentColor,
        confirmEnabled = confirmEnabled,
        confirmTestTag = "save_vehicle_button",
        onDismiss = onDismiss,
        onConfirm = {
            if (hasValidationErrors) {
                attemptedSubmit = true
                if (tankInvalid) showTechSpecs = true
                return@CarCareDialogFrame
            }
            val validYear = parsedYear!!
            val validOdo = parsedOdo!!
            val resolvedPowertrainCode = if (isCreatingNew) selectedPowertrain.code else vehicleToEdit!!.powertrain
            val resolvedVolumeCode = if (isCreatingNew) selectedVolume.code else vehicleToEdit!!.volumeUnit
            val resolvedFuelType = if (selectedPowertrain == VehiclePowertrain.EV) "Điện EV" else selectedFuel
            val fallbackCap = if (selectedPowertrain == VehiclePowertrain.EV) 50.0 else 40.0
            val base = vehicleToEdit ?: Vehicle(
                name = name.trim(),
                plateNumber = plate.trim(),
                powertrain = resolvedPowertrainCode,
                currencyCode = selectedCurrency.code,
                distanceUnit = selectedDistance.code,
                volumeUnit = resolvedVolumeCode
            )
            val vehicle = base.copy(
                name = name.trim(),
                plateNumber = plate.trim(),
                brand = brand.trim(),
                model = model.trim(),
                year = validYear,
                currentOdo = validOdo,
                lastOdoUpdatedAt = if (vehicleToEdit?.currentOdo != validOdo) {
                    System.currentTimeMillis()
                } else {
                    vehicleToEdit?.lastOdoUpdatedAt ?: System.currentTimeMillis()
                },
                fuelType = resolvedFuelType,
                powertrain = resolvedPowertrainCode,
                transmission = transmission.trim(),
                engineSpec = engineSpec.trim(),
                tankCapacityLiters = parsedTank ?: fallbackCap,
                colorHex = selectedColor,
                isDefault = isDefault,
                note = note.trim(),
                currencyCode = vehicleToEdit?.currencyCode ?: selectedCurrency.code,
                distanceUnit = vehicleToEdit?.distanceUnit ?: selectedDistance.code,
                volumeUnit = resolvedVolumeCode
            )
            onSave(vehicle)
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                nameTouched = true
            },
            label = { Text(strings.vehicleNameLabel) },
            placeholder = { Text(strings.vehicleNamePlaceholder) },
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it, color = colors.racingRed) } },
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vehicle_name_input")
        )

        OutlinedTextField(
            value = plate,
            onValueChange = { plate = it.uppercase() },
            label = { Text(strings.vehiclePlateLabel) },
            placeholder = { Text(strings.vehiclePlatePlaceholder) },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vehicle_plate_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text(strings.vehicleBrandLabel) },
                placeholder = { Text("Toyota, Honda, Mazda...") },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text(strings.vehicleModelLabel) },
                placeholder = { Text("Sedan, SUV, 1.5L...") },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = yearText,
                onValueChange = {
                    if (it.all { c -> c.isDigit() }) {
                        yearText = it
                        yearTouched = true
                    }
                },
                label = { Text(strings.vehicleYearLabel) },
                isError = yearError != null,
                supportingText = yearError?.let { { Text(it, color = colors.racingRed) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(0.8f)
            )
            val numberFormat = LocalNumberFormatPattern.current
            val (odoThousandsSep, _) = FormatUtils.resolveSeparators(activeUnitConfig, language, numberFormat)
            val odoVisualTransformation = remember(odoThousandsSep) {
                ThousandSeparatorVisualTransformation(odoThousandsSep)
            }
            OutlinedTextField(
                value = odoText,
                onValueChange = {
                    odoText = sanitizeIntegerDigits(it)
                    odoTouched = true
                },
                label = {
                    val unitShort = activeUnitConfig.distance.shortSymbol
                    Text(if (isVi) "ODO hiện tại ($unitShort) *" else "Current ODO ($unitShort) *")
                },
                isError = odoError != null,
                supportingText = odoError?.let { { Text(it, color = colors.racingRed) } },
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1.2f)
            )
        }

        // Powertrain & Unit Configuration Section: Editable ONLY on new vehicle creation; locked on edit.
        if (isCreatingNew) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialogSectionLabel(title = strings.vehicleUnitsSectionTitle)

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = strings.vehiclePowertrainLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VehiclePowertrain.entries.forEach { pt ->
                                QuickChoicePill(
                                    label = pt.displayLabel(language),
                                    selected = selectedPowertrain == pt,
                                    accentColor = accentColor,
                                    onClick = {
                                        selectedPowertrain = pt
                                        if (pt == VehiclePowertrain.EV) {
                                            selectedVolume = VolumeUnit.KWH
                                            selectedFuel = "Điện EV"
                                            if (tankCapText == "40.0" || tankCapText.isBlank()) {
                                                tankCapText = "50.0"
                                            }
                                            if (transmission == "CVT") {
                                                transmission = if (isVi) "Số đơn (EV)" else "Single-speed EV"
                                            }
                                        } else {
                                            if (selectedVolume == VolumeUnit.KWH) {
                                                selectedVolume = VolumeUnit.LITERS
                                            }
                                            if (selectedFuel == "Điện EV") {
                                                selectedFuel = "Xăng RON 95"
                                            }
                                            if (tankCapText == "50.0") {
                                                tankCapText = "40.0"
                                            }
                                            if (transmission == "Số đơn (EV)" || transmission == "Single-speed EV") {
                                                transmission = "CVT"
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("powertrain_${pt.code.lowercase()}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = strings.vehicleUnitsCurrencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(CurrencyOption.entries.toList()) { cur ->
                                QuickChoicePill(
                                    label = "${cur.code} (${cur.symbol})",
                                    selected = selectedCurrency == cur,
                                    accentColor = accentColor,
                                    onClick = { selectedCurrency = cur },
                                    modifier = Modifier.testTag("unit_currency_${cur.code.lowercase()}")
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.vehicleUnitsDistanceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DistanceUnit.entries.forEach { dist ->
                                    QuickChoicePill(
                                        label = dist.displayLabel(language),
                                        selected = selectedDistance == dist,
                                        accentColor = accentColor,
                                        onClick = { selectedDistance = dist },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("unit_distance_${dist.code.lowercase()}")
                                    )
                                }
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isElectric) {
                                    if (isVi) "Đơn vị điện" else "Energy Unit"
                                } else {
                                    strings.vehicleUnitsVolumeLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                            val allowedUnits = VolumeUnit.energyUnitsFor(selectedPowertrain)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                allowedUnits.forEach { vol ->
                                    QuickChoicePill(
                                        label = vol.displayLabel(language),
                                        selected = selectedVolume == vol,
                                        accentColor = accentColor,
                                        onClick = { selectedVolume = vol },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("unit_volume_${vol.code.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isVi) "Đo tiêu hao:" else "Consumption metric:",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                        ) {
                            Text(
                                text = activeUnitConfig.consumptionUnitLabel(),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("preview_consumption_metric")
                            )
                        }
                    }

                    if (isElectric) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Zap,
                                contentDescription = null,
                                tint = colors.mint,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = strings.evScheduleAutoFilteredHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mint
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Lock,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.vehicleUnitsImmutableNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.amber
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vehicle_units_locked_badge")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Lock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = strings.vehicleUnitsSectionTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.vehicleUnitsLockedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = activeUnitConfig.shortSummaryBadge(),
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (!isElectric) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DialogSectionLabel(title = strings.vehicleFuelTypeLabel)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FuelTypeOptions.filter { it != "Điện EV" }.forEach { fuel ->
                        val pillText = if (isVi) {
                            fuel.removePrefix("Xăng ").removePrefix("Dầu ")
                        } else {
                            when (fuel) {
                                "Xăng RON 95" -> "RON 95"
                                "Xăng E5" -> "E5 Gas"
                                "Dầu Diesel" -> "Diesel"
                                else -> fuel
                            }
                        }
                        QuickChoicePill(
                            label = pillText,
                            selected = selectedFuel == fuel,
                            accentColor = accentColor,
                            onClick = { selectedFuel = fuel },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogSectionLabel(title = strings.vehicleColorLabel)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VehicleColorOptions.forEach { hex ->
                    val isCurrent = selectedColor == hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (isCurrent) 3.dp else 1.dp,
                                color = if (isCurrent) colors.textPrimary else colors.outline.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                            .clickable { selectedColor = hex }
                    )
                }
            }
        }

        ExpandableFormSection(
            title = strings.vehicleTechSpecsTitle,
            subtitle = listOfNotNull(
                transmission.takeIf { it.isNotBlank() },
                tankCapText.takeIf { it.isNotBlank() }?.let { "$it ${activeUnitConfig.volume.shortSymbol}" },
                engineSpec.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank {
                if (isVi) "Hộp số, dung tích bình, động cơ, ghi chú..." else "Transmission, tank size, engine, notes..."
            },
            icon = LucideIcons.Gauge,
            expanded = showTechSpecs,
            onToggle = { showTechSpecs = !showTechSpecs }
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = transmission,
                    onValueChange = { transmission = it },
                    label = { Text(strings.vehicleTransmissionLabel) },
                    placeholder = { Text("CVT / AT / MT") },
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tankCapText,
                    onValueChange = {
                        tankCapText = it
                        tankTouched = true
                    },
                    label = {
                        val volShort = activeUnitConfig.volume.shortSymbol
                        Text(
                            if (isElectric) strings.vehicleBatteryCapacityLabel
                            else if (isVi) "Dung tích bình ($volShort)"
                            else "Tank Capacity ($volShort)"
                        )
                    },
                    isError = tankError != null,
                    supportingText = tankError?.let { { Text(it, color = colors.racingRed) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = engineSpec,
                onValueChange = { engineSpec = it },
                label = { Text(strings.vehicleEngineLabel) },
                placeholder = {
                    Text(
                        if (isElectric) {
                            if (isVi) "Ví dụ: Mô-tơ điện 150 kW (201 hp)" else "e.g. Dual-Motor AWD 250 kW"
                        } else {
                            if (isVi) "Ví dụ: 1.5L DOHC i-VTEC (119 hp)" else "e.g. 1.5L Turbo / 2.0L Hybrid"
                        }
                    )
                },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(strings.vehicleNoteLabel) },
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppUiTokens.InnerCardShape)
                .clickable { isDefault = !isDefault }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp)
            ) {
                Checkbox(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accentBlue,
                        checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                        uncheckedColor = colors.textTertiary
                    )
                )
                Text(
                    text = strings.vehicleSetDefaultLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
            }
        }
    }
}
