package com.example.data.model

enum class DistanceUnit(
    val code: String,
    val shortSymbol: String,
    val labelVi: String,
    val labelEn: String
) {
    KM("KM", "km", "Kilômét (km)", "Kilometers (km)"),
    MILES("MILES", "mi", "Dặm (miles)", "Miles (mi)");

    fun displayLabel(language: AppLanguage = AppLanguage.VI): String = when (this) {
        KM -> "km"
        MILES -> if (language == AppLanguage.VI) "miles" else "miles"
    }

    companion object {
        fun fromCode(raw: String?): DistanceUnit =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: KM
    }
}

enum class VehiclePowertrain(
    val code: String,
    val labelVi: String,
    val labelEn: String
) {
    GAS("GAS", "Xăng / Dầu", "Gas / Diesel"),
    EV("EV", "Xe điện (EV)", "Electric (EV)");

    fun displayLabel(language: AppLanguage = AppLanguage.VI): String =
        if (language == AppLanguage.VI) labelVi else labelEn

    companion object {
        fun fromCode(raw: String?): VehiclePowertrain =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: GAS
    }
}

enum class VolumeUnit(
    val code: String,
    val shortSymbol: String,
    val labelVi: String,
    val labelEn: String
) {
    LITERS("LITERS", "L", "Lít (L)", "Liters (L)"),
    GALLONS("GALLONS", "gal", "Gallon (gal)", "Gallons (gal)"),
    KWH("KWH", "kWh", "Điện năng (kWh)", "Electricity (kWh)");

    fun displayLabel(language: AppLanguage = AppLanguage.VI): String = when (this) {
        LITERS -> if (language == AppLanguage.VI) "Lít" else "Liters"
        GALLONS -> "Gallon"
        KWH -> "kWh"
    }

    companion object {
        fun liquidUnits(): List<VolumeUnit> = listOf(LITERS, GALLONS)

        fun energyUnitsFor(powertrain: VehiclePowertrain): List<VolumeUnit> =
            if (powertrain == VehiclePowertrain.EV) listOf(KWH) else liquidUnits()

        fun fromCode(raw: String?): VolumeUnit =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: LITERS
    }
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val decimals: Int,
    val symbolPrefix: Boolean,
    val fuelAmountPresets: List<Double>,
    val defaultCoffeeCost: Double,
    val defaultPhoCost: Double,
    val defaultMealCost: Double
) {
    VND("VND", "₫", 0, false, listOf(100_000.0, 200_000.0, 300_000.0, 500_000.0), 35_000.0, 55_000.0, 300_000.0),
    USD("USD", "$", 2, true, listOf(20.0, 40.0, 60.0, 80.0), 5.0, 15.0, 50.0),
    EUR("EUR", "€", 2, true, listOf(20.0, 40.0, 60.0, 80.0), 4.0, 14.0, 45.0),
    GBP("GBP", "£", 2, true, listOf(20.0, 40.0, 60.0, 80.0), 4.0, 13.0, 45.0),
    JPY("JPY", "¥", 0, true, listOf(2_000.0, 3_000.0, 5_000.0, 8_000.0), 500.0, 1_000.0, 4_000.0),
    AUD("AUD", "A$", 2, true, listOf(30.0, 50.0, 80.0, 100.0), 5.5, 18.0, 60.0),
    CAD("CAD", "C$", 2, true, listOf(30.0, 50.0, 80.0, 100.0), 5.5, 17.0, 55.0),
    SGD("SGD", "S$", 2, true, listOf(30.0, 50.0, 80.0, 100.0), 6.0, 12.0, 50.0);

    fun optionLabel(): String = "$code ($symbol)"

    companion object {
        fun fromCode(raw: String?): CurrencyOption =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: VND
    }
}

data class VehicleUnitConfig(
    val currency: CurrencyOption = CurrencyOption.VND,
    val distance: DistanceUnit = DistanceUnit.KM,
    val volume: VolumeUnit = VolumeUnit.LITERS,
    val powertrain: VehiclePowertrain = VehiclePowertrain.GAS
) {
    val isElectric: Boolean
        get() = powertrain == VehiclePowertrain.EV || volume == VolumeUnit.KWH

    val isMetricEconomy: Boolean
        get() = distance == DistanceUnit.KM && (volume == VolumeUnit.LITERS || isElectric)

    val isImperialMpg: Boolean
        get() = !isElectric && distance == DistanceUnit.MILES && volume == VolumeUnit.GALLONS

    val isImperialEvEfficiency: Boolean
        get() = isElectric && distance == DistanceUnit.MILES

    val isInverseEfficiency: Boolean
        get() = isImperialMpg || isImperialEvEfficiency

    fun consumptionUnitLabel(): String = when {
        isElectric && distance == DistanceUnit.MILES -> "mi/kWh"
        isElectric -> "kWh/100km"
        distance == DistanceUnit.KM && volume == VolumeUnit.LITERS -> "L/100km"
        distance == DistanceUnit.MILES && volume == VolumeUnit.GALLONS -> "MPG"
        distance == DistanceUnit.MILES && volume == VolumeUnit.LITERS -> "L/100mi"
        else -> "gal/100km"
    }

    fun per100DistanceLabel(): String = "100 ${distance.shortSymbol}"

    fun pricePerVolumeLabel(): String = "${currency.symbol}/${volume.shortSymbol}"

    fun costPerDistanceLabel(): String = "${currency.symbol}/${distance.shortSymbol}"

    fun shortSummaryBadge(): String = if (isElectric) {
        "EV • ${currency.code} (${currency.symbol}) • ${distance.shortSymbol} • ${consumptionUnitLabel()}"
    } else {
        "${currency.code} (${currency.symbol}) • ${distance.shortSymbol} • ${volume.shortSymbol}"
    }

    fun computeEconomyMetric(distanceDelta: Double, volumeAmount: Double): Double? {
        if (distanceDelta <= 0.0 || volumeAmount <= 0.0) return null
        return if (isInverseEfficiency) {
            distanceDelta / volumeAmount
        } else {
            (volumeAmount / distanceDelta) * 100.0
        }
    }

    fun isUnusuallyLowConsumption(volumePer100Distance: Double): Boolean {
        if (volumePer100Distance <= 0.0) return false
        return if (isElectric) {
            if (isImperialEvEfficiency) (100.0 / volumePer100Distance) > 7.0 else volumePer100Distance < 7.0
        } else {
            if (isImperialMpg) (100.0 / volumePer100Distance) > 70.0 else volumePer100Distance < 4.0
        }
    }

    companion object {
        val Default = VehicleUnitConfig()

        fun fromVehicle(vehicle: Vehicle?): VehicleUnitConfig {
            if (vehicle == null) return Default
            val isEv = vehicle.isElectric()
            val resolvedPowertrain = if (isEv) VehiclePowertrain.EV else VehiclePowertrain.fromCode(vehicle.powertrain)
            val resolvedVolume = if (isEv) VolumeUnit.KWH else VolumeUnit.fromCode(vehicle.volumeUnit)
            return VehicleUnitConfig(
                currency = CurrencyOption.fromCode(vehicle.currencyCode),
                distance = DistanceUnit.fromCode(vehicle.distanceUnit),
                volume = resolvedVolume,
                powertrain = resolvedPowertrain
            )
        }
    }
}
